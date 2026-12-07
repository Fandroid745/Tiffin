package com.example.tiffin.analytics

import android.util.Log

interface Analytics {
    fun trackEvent(event: String)

    companion object {
        const val EVENT_KITCHEN_LIST_VIEWED = "kitchen_list_viewed"
        const val EVENT_KITCHEN_SELECTED = "kitchen_selected"
        const val EVENT_PAYWALL_VIEWED = "paywall_viewed"
        const val EVENT_TRIAL_PURCHASE_COMPLETED = "trial_purchase_completed"
    }
}

class LogcatAnalytics(private val tag: String = "TiffinAnalytics") : Analytics {
    override fun trackEvent(event: String) {
        Log.d(tag, "Tracked event: $event")
    }
}
