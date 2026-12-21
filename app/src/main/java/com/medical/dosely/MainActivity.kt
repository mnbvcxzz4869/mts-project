package com.medical.dosely

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.jan.supabase.auth.auth
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.medical.dosely.data.remote.SupabaseClientProvider
import com.medical.dosely.ui.components.DoselyDestination
import com.medical.dosely.ui.screens.calendar.CalendarRoute
import com.medical.dosely.ui.screens.profile.ProfileRoute
import com.medical.dosely.ui.screens.profile.ProfileSetupRoute
import com.medical.dosely.ui.screens.scanner.ScanScreen
import com.medical.dosely.ui.screens.auth.SignInViewModel
import com.medical.dosely.ui.screens.auth.SignInScreen
import com.medical.dosely.ui.screens.auth.SignUpScreen
import com.medical.dosely.ui.screens.auth.SignUpViewModel
import com.medical.dosely.ui.screens.home.HomeRoute
import com.medical.dosely.ui.screens.stock.StockRoute
import com.medical.dosely.ui.theme.DoselyTheme

object Routes {
    const val SIGN_IN = "sign_in"
    const val SIGN_UP = "sign_up"
    const val PROFILE_SETUP = "profile_setup"
    const val HOME = "home"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            DoselyTheme {
                var start by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(Unit) {
                    val auth = SupabaseClientProvider.client.auth
                    auth.awaitInitialization()
                    val stayIn = this@MainActivity.getSharedPreferences("auth", MODE_PRIVATE)
                        .getBoolean("remember", false)
                    start = when {
                        auth.currentUserOrNull() == null -> Routes.SIGN_IN
                        stayIn -> Routes.HOME
                        else -> { runCatching { auth.signOut() }; Routes.SIGN_IN }
                    }
                }
                val startRoute = start
                val navController = rememberNavController()
                val onNavigate: (DoselyDestination) -> Unit = {
                    navController.navigateToTab(it)
                }

                if (startRoute != null) NavHost(
                    navController = navController,
                    startDestination = startRoute
                ) {
                    composable(Routes.SIGN_IN) {
                        val authViewModel: SignInViewModel = viewModel()
                        SignInScreen(
                            viewModel = authViewModel,
                            onSignUpClick = { navController.navigate(Routes.SIGN_UP) },
                            onSignInSuccess = {
                                this@MainActivity.getSharedPreferences("auth", MODE_PRIVATE).edit()
                                    .putBoolean("remember", authViewModel.uiState.value.rememberMe).apply()
                                navController.navigate(Routes.PROFILE_SETUP) {
                                    popUpTo(Routes.SIGN_IN) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(Routes.SIGN_UP) {
                        val signUpViewModel: SignUpViewModel = viewModel()
                        SignUpScreen(
                            viewModel = signUpViewModel,
                            onSignInClick = { navController.popBackStack() },
                            onSignUpSuccess = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.PROFILE_SETUP) {
                        ProfileSetupRoute(onDone = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.PROFILE_SETUP) { inclusive = true }
                            }
                        })
                    }

                    composable(Routes.HOME) {
                        HomeRoute(onNavigate = onNavigate)
                    }

                    composable(DoselyDestination.Scanner.route) {
                        ScanScreen(
                            onSaved = {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.HOME) { inclusive = true }
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(DoselyDestination.Calendar.route) {
                        CalendarRoute(onNavigate = onNavigate)
                    }

                    composable(DoselyDestination.Profile.route) {
                        ProfileRoute(
                            onNavigate = onNavigate,
                            onLoggedOut = {
                                navController.navigate(Routes.SIGN_IN) {
                                    popUpTo(Routes.HOME) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(DoselyDestination.Stock.route) {
                        StockRoute(onNavigate = onNavigate)
                    }
                }

            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideNavBar()
    }

    private fun hideNavBar() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = true
        controller.isAppearanceLightNavigationBars = true
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.navigationBars())
    }
}

private fun NavHostController.navigateToTab(destination: DoselyDestination) {
    navigate(destination.route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}