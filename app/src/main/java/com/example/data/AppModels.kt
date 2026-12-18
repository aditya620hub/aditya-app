package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "customer", // "admin" | "customer"
    val customerId: String = "",
    val customerCode: String = "",
    val shopName: String = "",
    val mobile: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val packType: String = "SMALL", // "SMALL" | "BIG"
    val hsnCode: String = "1905",
    val packetRate: Double = 0.0,
    val petiRate: Double = 0.0,
    val packetsPerPeti: Int = 12,
    val readyStockPackets: Int = 0,
    val customPhotoBase64: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerAccount(
    @DocumentId val id: String = "",
    val customerCode: String = "",
    val shopName: String = "",
    val mobile: String = "",
    val address: String = "",
    val gstinPanAadhar: String = "",
    val linkPin: String = "",
    val linkedUid: String = "",
    val linkedEmail: String? = null,
    val totalPacketsSupplied: Int = 0,
    val totalBilledAmount: Double = 0.0,
    val totalPaidAmount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val dueAmount: Double
        get() = (totalBilledAmount - totalPaidAmount).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val productId: String = "",
    val productName: String = "",
    val packType: String = "SMALL",
    val hsnCode: String = "1905",
    val unit: String = "PACKET", // "PACKET" | "PETI"
    val quantity: Int = 0,
    val packetsPerPeti: Int = 12,
    val totalPackets: Int = 0,
    val rate: Double = 0.0,
    val amount: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "productName" to productName,
        "packType" to packType,
        "hsnCode" to hsnCode,
        "unit" to unit,
        "quantity" to quantity,
        "packetsPerPeti" to packetsPerPeti,
        "totalPackets" to totalPackets,
        "rate" to rate,
        "amount" to amount
    )
}

enum class OrderStatus(val value: String, val labelHinglish: String) {
    PENDING("pending", "Pending"),
    PACKED("packed", "Pack Ho Gaya"),
    DISPATCHED("dispatched", "Bhej Diya Gaya");

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class RuskOrder(
    @DocumentId val id: String = "",
    val billNumber: String = "",
    val customerId: String = "",
    val customerUid: String = "",
    val customerName: String = "",
    val customerMobile: String = "",
    val customerAddress: String = "",
    val customerGstin: String = "",
    val items: List<OrderLineItem> = emptyList(),
    val totalPackets: Int = 0,
    val subtotal: Double = 0.0,
    val gstEnabled: Boolean = false,
    val gstRatePercent: Double = 0.0,
    val cgstAmount: Double = 0.0,
    val sgstAmount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val status: String = "pending",
    val vehicleNumber: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: OrderStatus
        get() = OrderStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerUid: String = "",
    val customerName: String = "",
    val amount: Double = 0.0,
    val mode: String = "CASH", // "CASH" | "UPI" | "BANK"
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RawMaterialItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val unit: String = "kg",
    val currentStock: Double = 0.0,
    val minThreshold: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RawMaterialLog(
    @DocumentId val id: String = "",
    val materialId: String = "",
    val materialName: String = "",
    val entryType: String = "IN", // "IN" | "OUT"
    val quantity: Double = 0.0,
    val unit: String = "kg",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkerProfile(
    @DocumentId val id: String = "",
    val name: String = "",
    val role: String = "",
    val mobile: String = "",
    val wageType: String = "DAILY", // "DAILY" | "MONTHLY"
    val wageRate: Double = 0.0,
    val totalEarned: Double = 0.0,
    val totalPaid: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val balanceDue: Double
        get() = (totalEarned - totalPaid).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class WorkerEntry(
    @DocumentId val id: String = "",
    val workerId: String = "",
    val workerName: String = "",
    val entryType: String = "ATTENDANCE_FULL", // "ATTENDANCE_FULL" | "ATTENDANCE_HALF" | "ABSENT" | "PAYMENT"
    val amountEarned: Double = 0.0,
    val amountPaid: Double = 0.0,
    val dateLabel: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
