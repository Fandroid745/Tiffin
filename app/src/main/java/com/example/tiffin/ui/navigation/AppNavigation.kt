package com.example.tiffin.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.tiffin.ui.screens.KitchenDetailScreen
import com.example.tiffin.ui.screens.KitchenListScreen
import com.example.tiffin.ui.screens.PaywallScreen
import com.example.tiffin.viewmodel.KitchenUiState
import com.example.tiffin.viewmodel.KitchenViewModel
import com.example.tiffin.viewmodel.SubscriptionState
import com.example.tiffin.viewmodel.SubscriptionViewModel

object AppDestinations {
    const val KITCHEN_LIST = "kitchen_list"
    const val KITCHEN_DETAIL = "kitchen_detail/{kitchenId}"
    const val PAYWALL = "paywall"

    fun kitchenDetailRoute(kitchenId: String): String = "kitchen_detail/$kitchenId"
}

@Composable
fun AppNavigation(
    kitchenViewModel: KitchenViewModel,
    subscriptionViewModel: SubscriptionViewModel,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val subscriptionState by subscriptionViewModel.subscriptionState.collectAsStateWithLifecycle()
    val kitchenUiState by kitchenViewModel.uiState.collectAsStateWithLifecycle()

    // Flag to ensure auto-redirect to paywall on 3rd launch happens only once per launch
    var hasAutoRedirectedOnThirdLaunch by rememberSaveable { mutableStateOf(false) }

    val sessionLaunchCount by subscriptionViewModel.sessionLaunchCount.collectAsStateWithLifecycle()

    LaunchedEffect(subscriptionState, sessionLaunchCount) {
        val currentState = subscriptionState
        if (currentState is SubscriptionState.Free && sessionLaunchCount == 3 && !hasAutoRedirectedOnThirdLaunch) {
            hasAutoRedirectedOnThirdLaunch = true
            navController.navigate(AppDestinations.PAYWALL)
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppDestinations.KITCHEN_LIST,
        modifier = modifier
    ) {
        composable(AppDestinations.KITCHEN_LIST) {
            KitchenListScreen(
                kitchenViewModel = kitchenViewModel,
                subscriptionViewModel = subscriptionViewModel,
                onKitchenClick = { kitchen ->
                    navController.navigate(AppDestinations.kitchenDetailRoute(kitchen.id))
                }
            )
        }

        composable(
            route = AppDestinations.KITCHEN_DETAIL,
            arguments = listOf(
                navArgument("kitchenId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val kitchenId = backStackEntry.arguments?.getString("kitchenId")
            val currentKitchen = (kitchenUiState as? KitchenUiState.Success)
                ?.kitchens
                ?.find { it.id == kitchenId }

            KitchenDetailScreen(
                kitchen = currentKitchen,
                isLoading = kitchenUiState is KitchenUiState.Loading,
                hasError = kitchenUiState is KitchenUiState.Error,
                onRetry = { kitchenViewModel.loadKitchens() },
                subscriptionViewModel = subscriptionViewModel,
                onBackClick = { navController.popBackStack() },
                onSubscribeClick = { navController.navigate(AppDestinations.PAYWALL) }
            )
        }

        composable(AppDestinations.PAYWALL) {
            PaywallScreen(
                subscriptionViewModel = subscriptionViewModel,
                onBackClick = { navController.popBackStack() },
                onPurchaseSuccess = {
                    navController.popBackStack()
                }
            )
        }
    }
}
