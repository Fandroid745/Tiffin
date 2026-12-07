package com.example.tiffin.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tiffin_preferences")

data class SubscriptionInfo(
    val hasPurchasedTrial: Boolean,
    val purchaseTimestamp: Long,
    val activationTimestamp: Long
)

class DataStoreManager(private val context: Context) {

    companion object {
        val KEY_LAUNCH_COUNT = intPreferencesKey("launch_count")
        val KEY_HAS_PURCHASED_TRIAL = booleanPreferencesKey("has_purchased_trial")
        val KEY_PURCHASE_TIMESTAMP = longPreferencesKey("purchase_timestamp")
        val KEY_ACTIVATION_TIMESTAMP = longPreferencesKey("activation_timestamp")

        const val TWENTY_FOUR_HOURS_MS = 24 * 60 * 60 * 1000L
    }

    val launchCountFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAUNCH_COUNT] ?: 0
    }

    val subscriptionInfoFlow: Flow<SubscriptionInfo> = context.dataStore.data.map { prefs ->
        SubscriptionInfo(
            hasPurchasedTrial = prefs[KEY_HAS_PURCHASED_TRIAL] ?: false,
            purchaseTimestamp = prefs[KEY_PURCHASE_TIMESTAMP] ?: 0L,
            activationTimestamp = prefs[KEY_ACTIVATION_TIMESTAMP] ?: 0L
        )
    }

    suspend fun incrementLaunchCount(): Int {
        var newCount = 1
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_LAUNCH_COUNT] ?: 0
            newCount = current + 1
            prefs[KEY_LAUNCH_COUNT] = newCount
        }
        return newCount
    }

    suspend fun recordTrialPurchase(nowMillis: Long = System.currentTimeMillis()): SubscriptionInfo {
        val activationTime = nowMillis + TWENTY_FOUR_HOURS_MS
        context.dataStore.edit { prefs ->
            prefs[KEY_HAS_PURCHASED_TRIAL] = true
            prefs[KEY_PURCHASE_TIMESTAMP] = nowMillis
            prefs[KEY_ACTIVATION_TIMESTAMP] = activationTime
        }
        return SubscriptionInfo(
            hasPurchasedTrial = true,
            purchaseTimestamp = nowMillis,
            activationTimestamp = activationTime
        )
    }
}
