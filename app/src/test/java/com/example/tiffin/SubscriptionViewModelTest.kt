package com.example.tiffin

import com.example.tiffin.data.local.DataStoreManager
import com.example.tiffin.data.local.SubscriptionInfo
import com.example.tiffin.viewmodel.SubscriptionState
import com.example.tiffin.viewmodel.SubscriptionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionViewModelTest {

    @Test
    fun deriveSubscriptionState_unpurchased_returnsFree() {
        val subInfo = SubscriptionInfo(
            hasPurchasedTrial = false,
            purchaseTimestamp = 0L,
            activationTimestamp = 0L
        )
        val state = SubscriptionViewModel.deriveSubscriptionState(
            subInfo = subInfo,
            launchCount = 3,
            currentTimeMillis = 100000L
        )

        assertTrue(state is SubscriptionState.Free)
        assertEquals(3, (state as SubscriptionState.Free).launchCount)
        assertFalse(state.isPaidUser)
    }

    @Test
    fun deriveSubscriptionState_purchasedBefore24Hours_returnsTrialActive() {
        val purchaseTime = 1000000L
        val activationTime = purchaseTime + DataStoreManager.TWENTY_FOUR_HOURS_MS
        val currentTime = purchaseTime + 3600000L // 1 hour after purchase

        val subInfo = SubscriptionInfo(
            hasPurchasedTrial = true,
            purchaseTimestamp = purchaseTime,
            activationTimestamp = activationTime
        )

        val state = SubscriptionViewModel.deriveSubscriptionState(
            subInfo = subInfo,
            launchCount = 5,
            currentTimeMillis = currentTime
        )

        assertTrue(state is SubscriptionState.TrialActive)
        val trialState = state as SubscriptionState.TrialActive
        assertEquals(purchaseTime, trialState.purchaseTimestamp)
        assertEquals(activationTime, trialState.activationTimestamp)
        assertTrue(state.isPaidUser)
    }

    @Test
    fun deriveSubscriptionState_purchasedAfter24Hours_returnsSubscriptionActive() {
        val purchaseTime = 1000000L
        val activationTime = purchaseTime + DataStoreManager.TWENTY_FOUR_HOURS_MS
        val currentTime = activationTime + 1000L // Just after 24 hours

        val subInfo = SubscriptionInfo(
            hasPurchasedTrial = true,
            purchaseTimestamp = purchaseTime,
            activationTimestamp = activationTime
        )

        val state = SubscriptionViewModel.deriveSubscriptionState(
            subInfo = subInfo,
            launchCount = 5,
            currentTimeMillis = currentTime
        )

        assertTrue(state is SubscriptionState.SubscriptionActive)
        val activeState = state as SubscriptionState.SubscriptionActive
        assertEquals(activationTime, activeState.activationTimestamp)
        assertTrue(state.isPaidUser)
    }

    @Test
    fun deriveSubscriptionState_atActivationInstant_returnsSubscriptionActive() {
        val purchaseTime = 1000000L
        val activationTime = purchaseTime + DataStoreManager.TWENTY_FOUR_HOURS_MS

        val subInfo = SubscriptionInfo(
            hasPurchasedTrial = true,
            purchaseTimestamp = purchaseTime,
            activationTimestamp = activationTime
        )

        val state = SubscriptionViewModel.deriveSubscriptionState(
            subInfo = subInfo,
            launchCount = 5,
            currentTimeMillis = activationTime
        )

        assertTrue(state is SubscriptionState.SubscriptionActive)
    }

    @Test
    fun formatActivationDate_validTimestamp_returnsFormattedString() {
        val timestamp = 1771924200000L // Non-zero epoch millis
        val formatted = SubscriptionViewModel.formatActivationDate(timestamp)

        assertTrue(formatted.isNotEmpty())
    }

    @Test
    fun formatActivationDate_zeroTimestamp_returnsEmptyString() {
        assertEquals("", SubscriptionViewModel.formatActivationDate(0L))
    }
}
