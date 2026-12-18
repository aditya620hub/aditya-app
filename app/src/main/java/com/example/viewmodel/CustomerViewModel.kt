package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CustomerAccount
import com.example.data.FactoryRepository
import com.example.data.OrderLineItem
import com.example.data.PaymentRecord
import com.example.data.ProductItem
import com.example.data.RuskOrder
import com.example.data.UiState
import com.example.data.unwrapFirestoreException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CustomerViewModel(
    private val repository: FactoryRepository,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }

    val products: StateFlow<UiState<List<ProductItem>>> = repository.observeProducts()
        .map<List<ProductItem>, UiState<List<ProductItem>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Rates load nahi ho paye."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myProfile: StateFlow<UiState<CustomerAccount?>> = repository.observeMyCustomerProfile(currentUserId)
        .map<CustomerAccount?, UiState<CustomerAccount?>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Aapka khata load nahi ho paya."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myOrders: StateFlow<UiState<List<RuskOrder>>> = repository.observeMyOrders(currentUserId)
        .map<List<RuskOrder>, UiState<List<RuskOrder>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Aapke orders load nahi ho paye."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myPayments: StateFlow<UiState<List<PaymentRecord>>> = repository.observeMyPayments(currentUserId)
        .map<List<PaymentRecord>, UiState<List<PaymentRecord>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Payment hisab load nahi ho paya."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun placeOrder(
        customer: CustomerAccount,
        lineItems: List<OrderLineItem>,
        notes: String,
        onOrderSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.placeOrder(
                customer = customer,
                lineItems = lineItems,
                gstEnabled = false,
                gstRatePercent = 0.0,
                notes = notes
            ).onSuccess { billNo ->
                _isBusy.value = false
                _actionMessage.value = "Aapka Order ($billNo) factory bhej diya gaya hai!"
                onOrderSuccess(billNo)
            }.onFailure { err ->
                _isBusy.value = false
                _actionMessage.value = err.localizedMessage ?: "Order submit nahi ho paya."
            }
        }
    }
}
