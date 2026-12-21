package com.medical.dosely

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.medical.dosely.data.remote.SupabaseClientProvider
import com.medical.dosely.ui.components.DoselyBottomNavBar
import com.medical.dosely.ui.components.DoselyDestination
import com.medical.dosely.ui.theme.DoselyTheme
import io.github.jan.supabase.auth.auth
import com.medical.dosely.ui.screens.scanner.ScanScreen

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
                        PlaceholderScreen("Sign In (Member 2)")
                    }

                    composable(Routes.SIGN_UP) {
                        PlaceholderScreen("Sign Up (Member 2)")
                    }

                    composable(Routes.PROFILE_SETUP) {
                        PlaceholderScreen("Profile Setup (Member 2)")
                    }

                    composable(Routes.HOME) {
                        PlaceholderTabScreen("Home (Member 3)", DoselyDestination.Home, onNavigate)
                    }

                    composable(DoselyDestination.Scanner.route) {
                        ScanScreen(
                            onSaved = {
                                navController.navigate(DoselyDestination.Stock.route) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(DoselyDestination.Calendar.route) {
                        PlaceholderTabScreen("Calendar (Member 5)", DoselyDestination.Calendar, onNavigate)
                    }

                    composable(DoselyDestination.Profile.route) {
                        PlaceholderTabScreen("Profile (Member 2)", DoselyDestination.Profile, onNavigate)
                    }

                    composable(DoselyDestination.Stock.route) {
                        PlaceholderTabScreen("Stock (Member 5)", DoselyDestination.Stock, onNavigate)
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

@Composable
private fun PlaceholderScreen(label: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(label)
    }
}

@Composable
private fun PlaceholderTabScreen(
    label: String,
    current: DoselyDestination,
    onNavigate: (DoselyDestination) -> Unit
) {
    Scaffold(bottomBar = { DoselyBottomNavBar(current = current, onNavigate = onNavigate) }) { inner ->
        Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
            Text(label)
        }
    }
}

private fun NavHostController.navigateToTab(destination: DoselyDestination) {
    navigate(destination.route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
