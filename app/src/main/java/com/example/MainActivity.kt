package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.i18n.Localization
import com.example.model.FlightMode
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AppRoutes
import com.example.ui.screens.DroneCollectionScreen
import com.example.ui.screens.EnvironmentBrowserScreen
import com.example.ui.screens.FlightHistoryScreen
import com.example.ui.screens.FlightScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MediaGalleryScreen
import com.example.ui.screens.ScenarioStudioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TutorialScreen
import com.example.ui.theme.MoonStudioTheme
import com.example.viewmodel.SimulatorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MoonStudioTheme {
                MoonDroneSimulatorApp()
            }
        }
    }
}

@Composable
fun MoonDroneSimulatorApp(
    vm: SimulatorViewModel = viewModel()
) {
    val navController = rememberNavController()
    val startup by vm.startup.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val scenarios by vm.scenarios.collectAsStateWithLifecycle()
    val strings = Localization.strings(prefs.language)

    NavHost(
        navController = navController,
        startDestination = AppRoutes.SPLASH
    ) {
        composable(AppRoutes.SPLASH) {
            SplashScreen(
                startup = startup,
                strings = strings,
                onFinished = {
                    navController.navigate(AppRoutes.HOME) {
                        popUpTo(AppRoutes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(AppRoutes.HOME) {
            HomeScreen(
                prefs = prefs,
                scenarios = scenarios,
                strings = strings,
                onStartNewFlight = {
                    vm.startNewFlight(prefs.selectedEnvironment, FlightMode.NORMAL)
                    navController.navigate(AppRoutes.FLIGHT)
                },
                onContinueFlight = {
                    vm.continueLastFlight()
                    navController.navigate(AppRoutes.FLIGHT)
                },
                onFreeFlight = {
                    vm.startNewFlight(prefs.selectedEnvironment, FlightMode.FREE_FLIGHT)
                    navController.navigate(AppRoutes.FLIGHT)
                },
                onLaunchEnvironment = { env ->
                    vm.startNewFlight(env, FlightMode.NORMAL)
                    navController.navigate(AppRoutes.FLIGHT)
                },
                onLaunchScenario = { scenario ->
                    vm.launchScenario(scenario)
                    navController.navigate(AppRoutes.FLIGHT)
                },
                onNavigate = { route -> navController.navigate(route) }
            )
        }

        composable(AppRoutes.FLIGHT) {
            FlightScreen(
                vm = vm,
                onExit = {
                    vm.exitFlightScreen()
                    navController.popBackStack()
                },
                onOpenMediaGallery = {
                    navController.navigate(AppRoutes.MEDIA)
                }
            )
        }

        composable(AppRoutes.ENVIRONMENTS) {
            EnvironmentBrowserScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onLaunchFlight = { env ->
                    vm.startNewFlight(env, FlightMode.NORMAL)
                    navController.navigate(AppRoutes.FLIGHT)
                }
            )
        }

        composable(AppRoutes.DRONES) {
            DroneCollectionScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onLaunchFlight = {
                    vm.startNewFlight(prefs.selectedEnvironment, FlightMode.NORMAL)
                    navController.navigate(AppRoutes.FLIGHT)
                }
            )
        }

        composable(AppRoutes.SCENARIOS) {
            ScenarioStudioScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onLaunchScenario = { scenario ->
                    vm.launchScenario(scenario)
                    navController.navigate(AppRoutes.FLIGHT)
                }
            )
        }

        composable(AppRoutes.HISTORY) {
            FlightHistoryScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onLaunchReplay = { session ->
                    vm.startReplaySession(session)
                    navController.navigate(AppRoutes.FLIGHT)
                }
            )
        }

        composable(AppRoutes.MEDIA) {
            MediaGalleryScreen(
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.TUTORIAL) {
            TutorialScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onStartGuidedFlight = {
                    vm.startNewFlight(prefs.selectedEnvironment, FlightMode.NORMAL, guidedTutorial = true)
                    navController.navigate(AppRoutes.FLIGHT)
                }
            )
        }

        composable(AppRoutes.SETTINGS) {
            SettingsScreen(
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.ABOUT) {
            AboutScreen(
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
