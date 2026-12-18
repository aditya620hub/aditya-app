package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

sealed interface SessionRole {
    data object UnlinkedCustomer : SessionRole
    data class Admin(val profile: UserProfile) : SessionRole
    data class Customer(val profile: UserProfile) : SessionRole
}

class FactoryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Login zaroori hai.")

    private fun buildLinkKey(code: String, mobile: String, pin: String): String {
        val cleanCode = code.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_-]"), "")
        val cleanMob = mobile.trim().replace(Regex("[^0-9]"), "")
        val cleanPin = pin.trim().replace(Regex("[^A-Za-z0-9]"), "")
        return "${cleanCode}_${cleanMob}_${cleanPin}"
    }

    // --- Session & Role Resolution ---

    suspend fun resolveSessionRole(): Result<SessionRole> {
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Signed out"))
            val uid = user.uid
            val email = user.email.orEmpty()
            val displayName = user.displayName ?: email.substringBefore("@").ifBlank { "User" }

            val isBootstrappedOwner = email.equals(CompanyInfo.OWNER_EMAIL, ignoreCase = true) && user.isEmailVerified
            val adminDocExists = try {
                db.collection("admins").document(uid).get().await().exists()
            } catch (_: Exception) {
                false
            }

            if (isBootstrappedOwner || adminDocExists) {
                val userDocRef = db.collection("users").document(uid)
                val existing = userDocRef.get().await()
                val profile = if (existing.exists()) {
                    existing.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: UserProfile(uid = uid, email = email, displayName = displayName, role = "admin")
                } else {
                    val payload = mapOf(
                        "uid" to uid,
                        "email" to email.take(150),
                        "displayName" to displayName.take(100),
                        "role" to "admin",
                        "customerId" to "",
                        "customerCode" to "OWNER",
                        "shopName" to CompanyInfo.NAME,
                        "mobile" to CompanyInfo.PHONE_PRIMARY,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    userDocRef.set(payload).await()
                    UserProfile(
                        id = uid,
                        uid = uid,
                        email = email,
                        displayName = displayName,
                        role = "admin",
                        customerCode = "OWNER",
                        shopName = CompanyInfo.NAME,
                        mobile = CompanyInfo.PHONE_PRIMARY
                    )
                }
                seedDefaultsIfEmpty()
                return Result.success(SessionRole.Admin(profile))
            }

            val userSnap = db.collection("users").document(uid).get().await()
            if (userSnap.exists()) {
                val profile = userSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (profile != null && profile.role == "customer" && profile.customerId.isNotBlank()) {
                    return Result.success(SessionRole.Customer(profile))
                }
            }
            Result.success(SessionRole.UnlinkedCustomer)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    suspend fun linkCustomerAccount(
        customerCode: String,
        mobile: String,
        pin: String
    ): Result<UserProfile> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Login karein"))
        val linkKey = buildLinkKey(customerCode, mobile, pin)
        if (linkKey.length < 10) {
            return Result.failure(IllegalArgumentException("Sahi Customer ID, Mobile aur 4-digit PIN daalein."))
        }
        return try {
            val linkSnap = db.collection("customer_links").document(linkKey).get().await()
            if (!linkSnap.exists()) {
                return Result.failure(IllegalArgumentException("Customer ID, Mobile ya PIN galat hai. Malik se confirm karein."))
            }
            val customerId = linkSnap.getString("customerId").orEmpty()
            val resolvedCode = linkSnap.getString("customerCode").orEmpty()
            val shopName = linkSnap.getString("shopName").orEmpty()
            val resolvedMobile = linkSnap.getString("mobile").orEmpty()
            if (customerId.isBlank()) {
                return Result.failure(IllegalStateException("Customer record incomplete hai."))
            }

            val user = auth.currentUser!!
            val email = user.email.orEmpty().take(150)
            val displayName = (user.displayName ?: shopName).take(100)

            val batch = db.batch()
            val customerRef = db.collection("customers").document(customerId)
            batch.update(
                customerRef,
                mapOf(
                    "linkedUid" to uid,
                    "linkedEmail" to email,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            )
            val userRef = db.collection("users").document(uid)
            batch.set(
                userRef,
                mapOf(
                    "uid" to uid,
                    "email" to email,
                    "displayName" to displayName,
                    "role" to "customer",
                    "customerId" to customerId,
                    "customerCode" to resolvedCode,
                    "shopName" to shopName,
                    "mobile" to resolvedMobile,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                UserProfile(
                    id = uid,
                    uid = uid,
                    email = email,
                    displayName = displayName,
                    role = "customer",
                    customerId = customerId,
                    customerCode = resolvedCode,
                    shopName = shopName,
                    mobile = resolvedMobile
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "customer_links/$linkKey")
            Result.failure(e)
        }
    }

    // --- Seeding Default 2 Products & 6 Raw Materials (Admin Only, First Launch) ---

    suspend fun seedDefaultsIfEmpty() {
        try {
            val productsSnap = db.collection("products").get().await()
            if (productsSnap.isEmpty) {
                val batch = db.batch()
                batch.set(
                    db.collection("products").document("small_pack"),
                    mapOf(
                        "name" to "Aradhya Milk Rusk - Small Pack",
                        "packType" to "SMALL",
                        "hsnCode" to "1905",
                        "packetRate" to 10.0,
                        "petiRate" to 240.0,
                        "packetsPerPeti" to 24,
                        "readyStockPackets" to 500,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("products").document("big_pack"),
                    mapOf(
                        "name" to "Aradhya Milk Rusk - Big Pack",
                        "packType" to "BIG",
                        "hsnCode" to "1905",
                        "packetRate" to 40.0,
                        "petiRate" to 480.0,
                        "packetsPerPeti" to 12,
                        "readyStockPackets" to 300,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }

            val rawSnap = db.collection("raw_materials").get().await()
            if (rawSnap.isEmpty) {
                val defaults = listOf(
                    Triple("maida", "Maida", "kg"),
                    Triple("cheeni", "Cheeni (Sugar)", "kg"),
                    Triple("oil_ghee", "Oil / Ghee", "litre"),
                    Triple("milk_powder", "Milk Powder", "kg"),
                    Triple("yeast", "Yeast", "kg"),
                    Triple("packing_roll", "Packing Plastic Roll", "roll")
                )
                val batch = db.batch()
                defaults.forEach { (id, name, unit) ->
                    batch.set(
                        db.collection("raw_materials").document(id),
                        mapOf(
                            "name" to name,
                            "unit" to unit,
                            "currentStock" to 0.0,
                            "minThreshold" to 25.0,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "products/seed")
        }
    }

    // --- Products (Shared Read, Admin Write) ---

    fun observeProducts(): Flow<List<ProductItem>> = flow {
        requireUserId()
        emitAll(
            db.collection("products")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProductItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { if (it.packType == "SMALL") 0 else 1 }
                }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr, OperationType.LIST, "products")
                    }
                    throw fsErr
                }
        )
    }

    suspend fun updateProduct(
        productId: String,
        packetRate: Double,
        petiRate: Double,
        packetsPerPeti: Int,
        readyStockPackets: Int,
        customPhotoBase64: String? = null,
        updatePhoto: Boolean = false
    ): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank())
            require(packetRate >= 0 && petiRate >= 0) { "Rate 0 ya usse zyada hona chahiye." }
            require(packetsPerPeti in 1..1000) { "Packets per Peti 1 se 1000 ke beech rakhein." }
            require(readyStockPackets >= 0) { "Stock negative nahi ho sakta." }

            val updates = mutableMapOf<String, Any>(
                "packetRate" to packetRate,
                "petiRate" to petiRate,
                "packetsPerPeti" to packetsPerPeti,
                "readyStockPackets" to readyStockPackets,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (updatePhoto && customPhotoBase64 != null) {
                require(customPhotoBase64.length <= 390000) { "Photo size thoda chhota chunein." }
                updates["customPhotoBase64"] = customPhotoBase64
            }
            db.collection("products").document(productId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Customers (Admin All, Customer Self Only) ---

    fun observeAllCustomers(): Flow<List<CustomerAccount>> =
        db.collection("customers")
            .snapshots()
            .map { snap ->
                snap.toObjects(CustomerAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = error.unwrapFirestoreException()
                if (auth.currentUser != null) handleFirestoreError(fsErr, OperationType.LIST, "customers")
                throw fsErr
            }

    fun observeMyCustomerProfile(uid: String): Flow<CustomerAccount?> =
        db.collection("customers")
            .whereEqualTo("linkedUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(CustomerAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .firstOrNull()
            }
            .catch { error ->
                val fsErr = error.unwrapFirestoreException()
                if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr, OperationType.LIST, "customers")
                throw fsErr
            }

    suspend fun createCustomer(
        shopName: String,
        mobile: String,
        address: String,
        gstinPanAadhar: String,
        customCode: String? = null
    ): Result<CustomerAccount> {
        return try {
            requireUserId()
            val cleanName = shopName.trim().take(100)
            val cleanMobile = mobile.trim().replace(Regex("[^0-9+]"), "").take(20)
            val cleanAddress = address.trim().take(250)
            val cleanGstin = gstinPanAadhar.trim().uppercase(Locale.US).take(40)
            require(cleanName.length >= 2) { "Dukan / Party ka naam kam se kam 2 akshar ka ho." }
            require(cleanMobile.length >= 6) { "Sahi mobile number daalein." }

            val code = customCode?.trim()?.uppercase(Locale.US)?.takeIf { it.isNotBlank() }
                ?: "SDFP-${Random.nextInt(100, 999)}"
            val pin = Random.nextInt(1000, 9999).toString()

            val customerRef = db.collection("customers").document()
            val linkKey = buildLinkKey(code, cleanMobile, pin)
            val linkRef = db.collection("customer_links").document(linkKey)

            val batch = db.batch()
            batch.set(
                customerRef,
                mapOf(
                    "customerCode" to code,
                    "shopName" to cleanName,
                    "mobile" to cleanMobile,
                    "address" to cleanAddress,
                    "gstinPanAadhar" to cleanGstin,
                    "linkPin" to pin,
                    "linkedUid" to "",
                    "totalPacketsSupplied" to 0,
                    "totalBilledAmount" to 0.0,
                    "totalPaidAmount" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                linkRef,
                mapOf(
                    "customerId" to customerRef.id,
                    "customerCode" to code,
                    "shopName" to cleanName,
                    "mobile" to cleanMobile,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                CustomerAccount(
                    id = customerRef.id,
                    customerCode = code,
                    shopName = cleanName,
                    mobile = cleanMobile,
                    address = cleanAddress,
                    gstinPanAadhar = cleanGstin,
                    linkPin = pin
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "customers")
            Result.failure(e)
        }
    }

    // --- Orders (Admin All, Customer Own Only) ---

    fun observeAllOrders(): Flow<List<RuskOrder>> =
        db.collection("orders")
            .snapshots()
            .map { snap ->
                snap.toObjects(RuskOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = error.unwrapFirestoreException()
                if (auth.currentUser != null) handleFirestoreError(fsErr, OperationType.LIST, "orders")
                throw fsErr
            }

    fun observeMyOrders(uid: String): Flow<List<RuskOrder>> =
        db.collection("orders")
            .whereEqualTo("customerUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(RuskOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = error.unwrapFirestoreException()
                if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr, OperationType.LIST, "orders")
                throw fsErr
            }

    suspend fun placeOrder(
        customer: CustomerAccount,
        lineItems: List<OrderLineItem>,
        gstEnabled: Boolean,
        gstRatePercent: Double,
        notes: String
    ): Result<String> {
        return try {
            requireUserId()
            require(lineItems.isNotEmpty() && lineItems.size <= 10) { "Kam se kam 1 product chunein." }
            val totalPackets = lineItems.sumOf { it.totalPackets }
            require(totalPackets >= 1) { "Order quantity kam se kam 1 honi chahiye." }

            val subtotal = lineItems.sumOf { it.amount }
            val effectiveGst = if (gstEnabled) gstRatePercent.coerceIn(0.0, 28.0) else 0.0
            val totalGst = if (gstEnabled) (subtotal * effectiveGst) / 100.0 else 0.0
            val cgst = totalGst / 2.0
            val sgst = totalGst / 2.0
            val grandTotal = subtotal + totalGst

            val dateCode = SimpleDateFormat("yyMMdd", Locale.US).format(Date())
            val billNumber = "SDFP-$dateCode-${Random.nextInt(100, 999)}"
            val orderRef = db.collection("orders").document()

            val payload = mapOf(
                "billNumber" to billNumber,
                "customerId" to customer.id,
                "customerUid" to customer.linkedUid,
                "customerName" to customer.shopName.take(100),
                "customerMobile" to customer.mobile.take(20),
                "customerAddress" to customer.address.take(250),
                "customerGstin" to customer.gstinPanAadhar.take(40),
                "items" to lineItems.map { it.toMap() },
                "totalPackets" to totalPackets,
                "subtotal" to subtotal,
                "gstEnabled" to gstEnabled,
                "gstRatePercent" to effectiveGst,
                "cgstAmount" to cgst,
                "sgstAmount" to sgst,
                "grandTotal" to grandTotal,
                "status" to OrderStatus.PENDING.value,
                "vehicleNumber" to "",
                "notes" to notes.trim().take(250),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            orderRef.set(payload).await()
            Result.success(billNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "orders")
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatusAndDispatch(
        order: RuskOrder,
        newStatus: OrderStatus,
        vehicleNumber: String,
        gstEnabled: Boolean = order.gstEnabled,
        gstRatePercent: Double = order.gstRatePercent
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            val prevStatus = order.statusEnum
            val cleanVehicle = vehicleNumber.trim().uppercase(Locale.US).take(40)
            val subtotal = order.subtotal
            val effectiveGst = if (gstEnabled) gstRatePercent.coerceIn(0.0, 28.0) else 0.0
            val totalGst = if (gstEnabled) (subtotal * effectiveGst) / 100.0 else 0.0
            val cgst = totalGst / 2.0
            val sgst = totalGst / 2.0
            val grandTotal = subtotal + totalGst

            val batch = db.batch()
            val orderRef = db.collection("orders").document(order.id)
            batch.update(
                orderRef,
                mapOf(
                    "status" to newStatus.value,
                    "vehicleNumber" to cleanVehicle,
                    "gstEnabled" to gstEnabled,
                    "gstRatePercent" to effectiveGst,
                    "cgstAmount" to cgst,
                    "sgstAmount" to sgst,
                    "grandTotal" to grandTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // When transitioning into DISPATCHED for the first time, update customer supplied & billed totals and deduct ready stock
            if (prevStatus != OrderStatus.DISPATCHED && newStatus == OrderStatus.DISPATCHED) {
                val custRef = db.collection("customers").document(order.customerId)
                batch.update(
                    custRef,
                    mapOf(
                        "totalPacketsSupplied" to FieldValue.increment(order.totalPackets.toLong()),
                        "totalBilledAmount" to FieldValue.increment(grandTotal),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                order.items.groupBy { it.productId }.forEach { (prodId, items) ->
                    val packetsOut = items.sumOf { it.totalPackets }
                    if (prodId.isNotBlank() && packetsOut > 0) {
                        val prodSnap = db.collection("products").document(prodId).get().await()
                        val currentStock = (prodSnap.getLong("readyStockPackets") ?: 0L).toInt()
                        val newStock = (currentStock - packetsOut).coerceAtLeast(0)
                        batch.update(
                            db.collection("products").document(prodId),
                            mapOf(
                                "readyStockPackets" to newStock,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Payments (Admin Write, Customer Own Read) ---

    fun observeAllPayments(): Flow<List<PaymentRecord>> =
        db.collection("payments")
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = error.unwrapFirestoreException()
                if (auth.currentUser != null) handleFirestoreError(fsErr, OperationType.LIST, "payments")
                throw fsErr
            }

    fun observeMyPayments(uid: String): Flow<List<PaymentRecord>> =
        db.collection("payments")
            .whereEqualTo("customerUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = error.unwrapFirestoreException()
                if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr, OperationType.LIST, "payments")
                throw fsErr
            }

    suspend fun recordCustomerPayment(
        customer: CustomerAccount,
        amount: Double,
        mode: String,
        note: String
    ): Result<Unit> {
        return try {
            requireUserId()
            require(amount > 0) { "Payment amount 0 se zyada hona chahiye." }
            val cleanMode = if (mode in listOf("CASH", "UPI", "BANK")) mode else "CASH"

            val batch = db.batch()
            val payRef = db.collection("payments").document()
            batch.set(
                payRef,
                mapOf(
                    "customerId" to customer.id,
                    "customerUid" to customer.linkedUid,
                    "customerName" to customer.shopName.take(100),
                    "amount" to amount,
                    "mode" to cleanMode,
                    "note" to note.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("customers").document(customer.id),
                mapOf(
                    "totalPaidAmount" to FieldValue.increment(amount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "payments")
            Result.failure(e)
        }
    }

    // --- Raw Materials (Admin Only) ---

    fun observeRawMaterials(): Flow<List<RawMaterialItem>> =
        db.collection("raw_materials")
            .snapshots()
            .map { snap ->
                snap.toObjects(RawMaterialItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.name }
            }
            .catch { error ->
                val fsErr = error.unwrapFirestoreException()
                if (auth.currentUser != null) handleFirestoreError(fsErr, OperationType.LIST, "raw_materials")
                throw fsErr
            }

    fun observeRawMaterialLogs(): Flow<List<RawMaterialLog>> =
        db.collection("raw_material_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(RawMaterialLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                    .take(40)
            }
            .catch { error ->
                val fsErr = error.unwrapFirestoreException()
                if (auth.currentUser != null) handleFirestoreError(fsErr, OperationType.LIST, "raw_material_logs")
                throw fsErr
            }

    suspend fun recordRawMaterialMovement(
        material: RawMaterialItem,
        entryType: String, // "IN" | "OUT"
        quantity: Double,
        note: String
    ): Result<Unit> {
        return try {
            requireUserId()
            require(quantity > 0) { "Quantity 0 se zyada honi chahiye." }
            val nextStock = if (entryType == "IN") {
                material.currentStock + quantity
            } else {
                (material.currentStock - quantity).coerceAtLeast(0.0)
            }

            val batch = db.batch()
            batch.update(
                db.collection("raw_materials").document(material.id),
                mapOf(
                    "currentStock" to nextStock,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val logRef = db.collection("raw_material_logs").document()
            batch.set(
                logRef,
                mapOf(
                    "materialId" to material.id,
                    "materialName" to material.name.take(80),
                    "entryType" to if (entryType == "IN") "IN" else "OUT",
                    "quantity" to quantity,
                    "unit" to material.unit.take(20),
                    "note" to note.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "raw_materials/${material.id}")
            Result.failure(e)
        }
    }

    suspend fun addRawMaterial(name: String, unit: String, initialStock: Double, minThreshold: Double): Result<Unit> {
        return try {
            requireUserId()
            val cleanName = name.trim().take(80)
            val cleanUnit = unit.trim().take(20)
            require(cleanName.length >= 2 && cleanUnit.isNotBlank()) { "Naam aur Unit daalein." }
            db.collection("raw_materials").document().set(
                mapOf(
                    "name" to cleanName,
                    "unit" to cleanUnit,
                    "currentStock" to initialStock.coerceAtLeast(0.0),
                    "minThreshold" to minThreshold.coerceAtLeast(0.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "raw_materials")
            Result.failure(e)
        }
    }

    // --- Workers / Mazdoor Khata (Admin Only) ---

    fun observeWorkers(): Flow<List<WorkerProfile>> =
        db.collection("workers")
            .snapshots()
            .map { snap ->
                snap.toObjects(WorkerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.name }
            }
            .catch { error ->
                val fsErr = error.unwrapFirestoreException()
                if (auth.currentUser != null) handleFirestoreError(fsErr, OperationType.LIST, "workers")
                throw fsErr
            }

    fun observeWorkerEntries(): Flow<List<WorkerEntry>> =
        db.collection("worker_entries")
            .snapshots()
            .map { snap ->
                snap.toObjects(WorkerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                    .take(60)
            }
            .catch { error ->
                val fsErr = error.unwrapFirestoreException()
                if (auth.currentUser != null) handleFirestoreError(fsErr, OperationType.LIST, "worker_entries")
                throw fsErr
            }

    suspend fun addWorker(
        name: String,
        role: String,
        mobile: String,
        wageType: String,
        wageRate: Double
    ): Result<Unit> {
        return try {
            requireUserId()
            val cleanName = name.trim().take(80)
            val cleanRole = role.trim().take(60)
            require(cleanName.length >= 2 && cleanRole.length >= 2) { "Mazdoor ka naam aur kaam daalein." }
            require(wageRate >= 0) { "Majdoori 0 se kam nahi ho sakti." }

            db.collection("workers").document().set(
                mapOf(
                    "name" to cleanName,
                    "role" to cleanRole,
                    "mobile" to mobile.trim().take(20),
                    "wageType" to if (wageType == "MONTHLY") "MONTHLY" else "DAILY",
                    "wageRate" to wageRate,
                    "totalEarned" to 0.0,
                    "totalPaid" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "workers")
            Result.failure(e)
        }
    }

    suspend fun recordWorkerEntry(
        worker: WorkerProfile,
        entryType: String, // "ATTENDANCE_FULL" | "ATTENDANCE_HALF" | "ABSENT" | "PAYMENT"
        customAmount: Double = 0.0,
        note: String = ""
    ): Result<Unit> {
        return try {
            requireUserId()
            val earned = when (entryType) {
                "ATTENDANCE_FULL" -> if (worker.wageType == "MONTHLY") worker.wageRate / 30.0 else worker.wageRate
                "ATTENDANCE_HALF" -> (if (worker.wageType == "MONTHLY") worker.wageRate / 30.0 else worker.wageRate) / 2.0
                else -> 0.0
            }
            val paid = if (entryType == "PAYMENT") customAmount.coerceAtLeast(0.0) else 0.0
            val todayLabel = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())

            val batch = db.batch()
            val entryRef = db.collection("worker_entries").document()
            batch.set(
                entryRef,
                mapOf(
                    "workerId" to worker.id,
                    "workerName" to worker.name.take(80),
                    "entryType" to entryType,
                    "amountEarned" to earned,
                    "amountPaid" to paid,
                    "dateLabel" to todayLabel,
                    "note" to note.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("workers").document(worker.id),
                mapOf(
                    "totalEarned" to FieldValue.increment(earned),
                    "totalPaid" to FieldValue.increment(paid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "workers/${worker.id}")
            Result.failure(e)
        }
    }
}
