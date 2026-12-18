package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CustomerAccount
import com.example.data.FactoryRepository
import com.example.data.OrderLineItem
import com.example.data.OrderStatus
import com.example.data.PaymentRecord
import com.example.data.ProductItem
import com.example.data.RawMaterialItem
import com.example.data.RawMaterialLog
import com.example.data.RuskOrder
import com.example.data.UiState
import com.example.data.WorkerEntry
import com.example.data.WorkerProfile
import com.example.data.unwrapFirestoreException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminDashboardStats(
    val totalOrders: Int = 0,
    val pendingShipments: Int = 0,
    val completedShipments: Int = 0,
    val totalCollected: Double = 0.0,
    val totalMarketDue: Double = 0.0
)

class AdminViewModel(
    private val repository: FactoryRepository,
    @Suppress("unused") private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }

    val products: StateFlow<UiState<List<ProductItem>>> = repository.observeProducts()
        .map<List<ProductItem>, UiState<List<ProductItem>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Products load nahi ho paye."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val customers: StateFlow<UiState<List<CustomerAccount>>> = repository.observeAllCustomers()
        .map<List<CustomerAccount>, UiState<List<CustomerAccount>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Dukandar list load nahi ho payi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val orders: StateFlow<UiState<List<RuskOrder>>> = repository.observeAllOrders()
        .map<List<RuskOrder>, UiState<List<RuskOrder>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Orders load nahi ho paye."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val payments: StateFlow<UiState<List<PaymentRecord>>> = repository.observeAllPayments()
        .map<List<PaymentRecord>, UiState<List<PaymentRecord>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Payments load nahi ho paye."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val rawMaterials: StateFlow<UiState<List<RawMaterialItem>>> = repository.observeRawMaterials()
        .map<List<RawMaterialItem>, UiState<List<RawMaterialItem>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Kachcha Maal load nahi ho paya."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val rawMaterialLogs: StateFlow<List<RawMaterialLog>> = repository.observeRawMaterialLogs()
        .catch { err ->
            err.unwrapFirestoreException()
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val workers: StateFlow<UiState<List<WorkerProfile>>> = repository.observeWorkers()
        .map<List<WorkerProfile>, UiState<List<WorkerProfile>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Mazdoor list load nahi ho payi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val workerEntries: StateFlow<List<WorkerEntry>> = repository.observeWorkerEntries()
        .catch { err ->
            err.unwrapFirestoreException()
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _newlyCreatedCustomer = MutableStateFlow<CustomerAccount?>(null)
    val newlyCreatedCustomer: StateFlow<CustomerAccount?> = _newlyCreatedCustomer.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun dismissNewCustomerDialog() {
        _newlyCreatedCustomer.value = null
    }

    fun computeStats(
        orderList: List<RuskOrder>,
        customerList: List<CustomerAccount>
    ): AdminDashboardStats {
        val pending = orderList.count { it.statusEnum != OrderStatus.DISPATCHED }
        val completed = orderList.count { it.statusEnum == OrderStatus.DISPATCHED }
        val collected = customerList.sumOf { it.totalPaidAmount }
        val due = customerList.sumOf { it.dueAmount }
        return AdminDashboardStats(
            totalOrders = orderList.size,
            pendingShipments = pending,
            completedShipments = completed,
            totalCollected = collected,
            totalMarketDue = due
        )
    }

    fun createCustomer(shopName: String, mobile: String, address: String, gstinPanAadhar: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createCustomer(shopName, mobile, address, gstinPanAadhar)
                .onSuccess { cust ->
                    _isBusy.value = false
                    _newlyCreatedCustomer.value = cust
                    _actionMessage.value = "Naya Dukandar '${cust.shopName}' add ho gaya!"
                }
                .onFailure { err ->
                    _isBusy.value = false
                    _actionMessage.value = err.localizedMessage ?: "Dukandar add nahi ho paya."
                }
        }
    }

    fun updateProduct(
        productId: String,
        packetRate: Double,
        petiRate: Double,
        packetsPerPeti: Int,
        readyStockPackets: Int,
        customPhotoBase64: String? = null,
        updatePhoto: Boolean = false
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProduct(
                productId = productId,
                packetRate = packetRate,
                petiRate = petiRate,
                packetsPerPeti = packetsPerPeti,
                readyStockPackets = readyStockPackets,
                customPhotoBase64 = customPhotoBase64,
                updatePhoto = updatePhoto
            ).onSuccess {
                _isBusy.value = false
                _actionMessage.value = "Product rate aur stock update ho gaya!"
            }.onFailure { err ->
                _isBusy.value = false
                _actionMessage.value = err.localizedMessage ?: "Product update fail ho gaya."
            }
        }
    }

    fun updateOrderStatus(
        order: RuskOrder,
        newStatus: OrderStatus,
        vehicleNumber: String,
        gstEnabled: Boolean,
        gstRatePercent: Double
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateOrderStatusAndDispatch(order, newStatus, vehicleNumber, gstEnabled, gstRatePercent)
                .onSuccess {
                    _isBusy.value = false
                    _actionMessage.value = "Order ${order.billNumber} update ho gaya (${newStatus.labelHinglish})!"
                }
                .onFailure { err ->
                    _isBusy.value = false
                    _actionMessage.value = err.localizedMessage ?: "Order update nahi ho paya."
                }
        }
    }

    fun createAdminOrder(
        customer: CustomerAccount,
        lineItems: List<OrderLineItem>,
        gstEnabled: Boolean,
        gstRatePercent: Double,
        notes: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.placeOrder(customer, lineItems, gstEnabled, gstRatePercent, notes)
                .onSuccess { billNo ->
                    _isBusy.value = false
                    _actionMessage.value = "Bill $billNo ban gaya!"
                }
                .onFailure { err ->
                    _isBusy.value = false
                    _actionMessage.value = err.localizedMessage ?: "Bill nahi ban paya."
                }
        }
    }

    fun recordPayment(customer: CustomerAccount, amount: Double, mode: String, note: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.recordCustomerPayment(customer, amount, mode, note)
                .onSuccess {
                    _isBusy.value = false
                    _actionMessage.value = "Jama Payment record ho gaya!"
                }
                .onFailure { err ->
                    _isBusy.value = false
                    _actionMessage.value = err.localizedMessage ?: "Payment save nahi ho paya."
                }
        }
    }

    fun recordRawMaterialMovement(material: RawMaterialItem, entryType: String, quantity: Double, note: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.recordRawMaterialMovement(material, entryType, quantity, note)
                .onSuccess {
                    _isBusy.value = false
                    val label = if (entryType == "IN") "Stock Aaya" else "Stock Kharch Hua"
                    _actionMessage.value = "${material.name}: $label update ho gaya!"
                }
                .onFailure { err ->
                    _isBusy.value = false
                    _actionMessage.value = err.localizedMessage ?: "Stock update nahi ho paya."
                }
        }
    }

    fun addRawMaterial(name: String, unit: String, initialStock: Double, minThreshold: Double) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addRawMaterial(name, unit, initialStock, minThreshold)
                .onSuccess {
                    _isBusy.value = false
                    _actionMessage.value = "Naya Kachcha Maal '$name' add ho gaya!"
                }
                .onFailure { err ->
                    _isBusy.value = false
                    _actionMessage.value = err.localizedMessage ?: "Add nahi ho paya."
                }
        }
    }

    fun addWorker(name: String, role: String, mobile: String, wageType: String, wageRate: Double) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addWorker(name, role, mobile, wageType, wageRate)
                .onSuccess {
                    _isBusy.value = false
                    _actionMessage.value = "Mazdoor '$name' add ho gaya!"
                }
                .onFailure { err ->
                    _isBusy.value = false
                    _actionMessage.value = err.localizedMessage ?: "Mazdoor add nahi ho paya."
                }
        }
    }

    fun recordWorkerEntry(worker: WorkerProfile, entryType: String, customAmount: Double = 0.0, note: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            repository.recordWorkerEntry(worker, entryType, customAmount, note)
                .onSuccess {
                    _isBusy.value = false
                    _actionMessage.value = "${worker.name} ka hisab update ho gaya!"
                }
                .onFailure { err ->
                    _isBusy.value = false
                    _actionMessage.value = err.localizedMessage ?: "Hisab update nahi ho paya."
                }
        }
    }
}
