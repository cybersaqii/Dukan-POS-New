package com.example.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.models.*
import com.example.data.repository.FirebaseRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AdminViewModel(
    private val repository: FirebaseRepository = FirebaseRepository()
) : ViewModel() {

    val shopOwners: StateFlow<List<User>> = repository.getAllShopOwnersFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPaymentRequests: StateFlow<List<PaymentRequest>> = repository.getAllPaymentRequestsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingPaymentRequests: StateFlow<List<PaymentRequest>> = allPaymentRequests.map { list ->
        list.filter { it.status == "pending" }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appSettings: StateFlow<AppSettings> = repository.getAppSettingsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Platform-wide metrics
    val totalShopsCount: StateFlow<Int> = shopOwners.map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val activeSubscriptionsCount: StateFlow<Int> = shopOwners.map { list ->
        list.count { it.subscriptionEndDate > System.currentTimeMillis() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalMonthlyRevenue: StateFlow<Double> = allPaymentRequests.map { list ->
        list.filter { it.status == "approved" }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val trialUsersCount: StateFlow<Int> = shopOwners.map { list ->
        list.count { it.subscriptionStatus == "trial" && it.subscriptionEndDate > System.currentTimeMillis() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val expiredUsersCount: StateFlow<Int> = shopOwners.map { list ->
        list.count { it.subscriptionEndDate <= System.currentTimeMillis() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun approvePayment(request: PaymentRequest) {
        viewModelScope.launch {
            repository.approvePaymentRequest(request).fold(
                onSuccess = { _statusMessage.value = "Payment approved for ${request.shopName}!" },
                onFailure = { ex -> _statusMessage.value = "Approval failed: ${ex.message}" }
            )
        }
    }

    fun rejectPayment(requestId: String) {
        viewModelScope.launch {
            repository.rejectPaymentRequest(requestId).fold(
                onSuccess = { _statusMessage.value = "Payment request rejected." },
                onFailure = { ex -> _statusMessage.value = "Action failed: ${ex.message}" }
            )
        }
    }

    fun extendSubscription(uid: String, daysToAdd: Int) {
        viewModelScope.launch {
            repository.manuallyExtendSubscription(uid, daysToAdd).fold(
                onSuccess = { _statusMessage.value = "Subscription extended by $daysToAdd days." },
                onFailure = { ex -> _statusMessage.value = "Action failed: ${ex.message}" }
            )
        }
    }

    fun cancelSubscription(uid: String) {
        viewModelScope.launch {
            repository.cancelSubscription(uid).fold(
                onSuccess = { _statusMessage.value = "Subscription canceled." },
                onFailure = { ex -> _statusMessage.value = "Action failed: ${ex.message}" }
            )
        }
    }

    fun updateSettings(settings: AppSettings) {
        viewModelScope.launch {
            repository.updateAppSettings(settings).fold(
                onSuccess = { _statusMessage.value = "Payment settings updated." },
                onFailure = { ex -> _statusMessage.value = "Failed to update settings: ${ex.message}" }
            )
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
