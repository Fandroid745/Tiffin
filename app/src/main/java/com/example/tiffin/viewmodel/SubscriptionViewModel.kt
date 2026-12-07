package com.example.tiffin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.tiffin.analytics.Analytics
import com.example.tiffin.data.local.DataStoreManager
import com.example.tiffin.data.local.SubscriptionInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface SubscriptionState {
    val isPaidUser: Boolean

    /** Persisted subscription state has not been read yet. */
    data object Loading : SubscriptionState {
        override val isPaidUser: Boolean = false
    }

    data class Free(val launchCount: Int) : SubscriptionState {
        override val isPaidUser: Boolean = false
    }

    data class TrialActive(
        val purchaseTimestamp: Long,
        val activationTimestamp: Long,
        val formattedActivationDate: String
    ) : SubscriptionState {
        override val isPaidUser: Boolean = true
    }

    data class SubscriptionActive(
        val activationTimestamp: Long,
        val formattedActivationDate: String
    ) : SubscriptionState {
        override val isPaidUser: Boolean = true
    }
}

class SubscriptionViewModel(
    private val dataStoreManager: DataStoreManager,
    private val analytics: Analytics
) : ViewModel() {

    private var hasIncrementedLaunchInSession = false

    private val _sessionLaunchCount = MutableStateFlow<Int?>(null)
    val sessionLaunchCount: StateFlow<Int?> = _sessionLaunchCount.asStateFlow()

    /**
     * Emits the current time immediately and then once per [STATE_REFRESH_INTERVAL_MS]
     * so trial expiry is reflected without waiting for the next app resume.
     */
    private val clockFlow: Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(STATE_REFRESH_INTERVAL_MS)
        }
    }

    val subscriptionState: StateFlow<SubscriptionState> = combine(
        dataStoreManager.subscriptionInfoFlow,
        dataStoreManager.launchCountFlow,
        clockFlow
    ) { subInfo, launchCount, currentTimeMillis ->
        deriveSubscriptionState(subInfo, launchCount, currentTimeMillis)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SubscriptionState.Loading
    )

    fun incrementLaunchCountIfNeeded() {
        if (!hasIncrementedLaunchInSession) {
            hasIncrementedLaunchInSession = true
            viewModelScope.launch {
                _sessionLaunchCount.value = dataStoreManager.incrementLaunchCount()
            }
        }
    }

    fun simulateTrialPurchase(
        nowMillis: Long = System.currentTimeMillis(),
        onPurchasePersisted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            dataStoreManager.recordTrialPurchase(nowMillis)
            analytics.trackEvent(Analytics.EVENT_TRIAL_PURCHASE_COMPLETED)
            onPurchasePersisted()
        }
    }

    fun trackPaywallViewed() {
        analytics.trackEvent(Analytics.EVENT_PAYWALL_VIEWED)
    }

    fun trackKitchenListViewed() {
        analytics.trackEvent(Analytics.EVENT_KITCHEN_LIST_VIEWED)
    }

    fun trackKitchenSelected() {
        analytics.trackEvent(Analytics.EVENT_KITCHEN_SELECTED)
    }

    companion object {
        const val STATE_REFRESH_INTERVAL_MS = 30_000L

        fun formatActivationDate(timestamp: Long): String {
            if (timestamp == 0L) return ""
            val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            return sdf.format(Date(timestamp))
        }

        fun deriveSubscriptionState(
            subInfo: SubscriptionInfo,
            launchCount: Int,
            currentTimeMillis: Long
        ): SubscriptionState {
            if (!subInfo.hasPurchasedTrial) {
                return SubscriptionState.Free(launchCount)
            }
            val formattedDate = formatActivationDate(subInfo.activationTimestamp)
            return if (currentTimeMillis < subInfo.activationTimestamp) {
                SubscriptionState.TrialActive(
                    purchaseTimestamp = subInfo.purchaseTimestamp,
                    activationTimestamp = subInfo.activationTimestamp,
                    formattedActivationDate = formattedDate
                )
            } else {
                SubscriptionState.SubscriptionActive(
                    activationTimestamp = subInfo.activationTimestamp,
                    formattedActivationDate = formattedDate
                )
            }
        }
    }

    class Factory(
        private val dataStoreManager: DataStoreManager,
        private val analytics: Analytics
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SubscriptionViewModel(dataStoreManager, analytics) as T
        }
    }
}
