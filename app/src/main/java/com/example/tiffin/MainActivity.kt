package com.example.tiffin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.tiffin.analytics.LogcatAnalytics
import com.example.tiffin.data.local.DataStoreManager
import com.example.tiffin.data.repository.KitchenRepository
import com.example.tiffin.ui.navigation.AppNavigation
import com.example.tiffin.ui.theme.TiffinTheme
import com.example.tiffin.viewmodel.KitchenViewModel
import com.example.tiffin.viewmodel.SubscriptionViewModel

class MainActivity : ComponentActivity() {

    private lateinit var dataStoreManager: DataStoreManager
    private lateinit var repository: KitchenRepository
    private val analytics = LogcatAnalytics()

    private val kitchenViewModel: KitchenViewModel by viewModels {
        KitchenViewModel.Factory(repository)
    }

    private val subscriptionViewModel: SubscriptionViewModel by viewModels {
        SubscriptionViewModel.Factory(dataStoreManager, analytics)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        dataStoreManager = DataStoreManager(applicationContext)
        repository = KitchenRepository(applicationContext)

        // Increment launch count ONCE per app launch
        subscriptionViewModel.incrementLaunchCountIfNeeded()

        setContent {
            TiffinTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(
                        kitchenViewModel = kitchenViewModel,
                        subscriptionViewModel = subscriptionViewModel
                    )
                }
            }
        }
    }
}
