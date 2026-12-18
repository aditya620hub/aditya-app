package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FactoryRepository
import com.example.data.SessionRole
import com.example.data.UiState
import com.example.data.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SessionViewModel(
    private val repository: FactoryRepository,
    @Suppress("unused") private val currentUserId: String
) : ViewModel() {

    private val _sessionState = MutableStateFlow<UiState<SessionRole>>(UiState.Loading)
    val sessionState: StateFlow<UiState<SessionRole>> = _sessionState.asStateFlow()

    private val _linkBusy = MutableStateFlow(false)
    val linkBusy: StateFlow<Boolean> = _linkBusy.asStateFlow()

    private val _linkMessage = MutableStateFlow<String?>(null)
    val linkMessage: StateFlow<String?> = _linkMessage.asStateFlow()

    init {
        refreshRole()
    }

    fun refreshRole() {
        viewModelScope.launch {
            _sessionState.value = UiState.Loading
            repository.resolveSessionRole()
                .onSuccess { role ->
                    _sessionState.value = UiState.Success(role)
                }
                .onFailure { err ->
                    _sessionState.value = UiState.Error(err.localizedMessage ?: "Account load karne mein dikkat aayi.")
                }
        }
    }

    fun linkCustomer(customerCode: String, mobile: String, pin: String) {
        viewModelScope.launch {
            _linkBusy.value = true
            _linkMessage.value = null
            repository.linkCustomerAccount(customerCode, mobile, pin)
                .onSuccess { profile: UserProfile ->
                    _linkBusy.value = false
                    _sessionState.value = UiState.Success(SessionRole.Customer(profile))
                }
                .onFailure { err ->
                    _linkBusy.value = false
                    _linkMessage.value = err.localizedMessage ?: "Khata link nahi ho paya."
                }
        }
    }

    fun clearLinkMessage() {
        _linkMessage.value = null
    }
}
