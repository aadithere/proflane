package com.proflane.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.proflane.app.data.AppState
import com.proflane.app.data.SampleVehicles
import com.proflane.app.data.Vehicle
import com.proflane.app.ui.screens.AccountScreen
import com.proflane.app.ui.screens.BodyInspectionScreen
import com.proflane.app.ui.screens.BookObdScreen
import com.proflane.app.ui.screens.HomeScreen
import com.proflane.app.ui.screens.LoginScreen
import com.proflane.app.ui.screens.MarketScreen
import com.proflane.app.ui.screens.OnboardingScreen
import com.proflane.app.ui.screens.SavedVehiclesScreen
import com.proflane.app.ui.screens.ShapeScannerScreen
import com.proflane.app.ui.screens.SignUpScreen
import com.proflane.app.ui.screens.VehicleReportScreen

object Routes {
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val SIGNUP = "signup"
    const val HOME = "home"
    const val ACCOUNT = "account"
    const val SCANNER = "scanner"
    const val REPORT = "report"
    const val INSPECT = "inspect"
    const val SAVED = "saved"
    const val OBD = "obd"
    const val MARKET = "market"
}

private fun NavHostController.goTab(route: String) {
    navigate(route) {
        launchSingleTop = true
        popUpTo(Routes.HOME) { inclusive = false }
    }
}

@Composable
fun ProflaneApp() {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val state = remember { AppState(scope) }
    var selectedVehicle by remember { mutableStateOf(SampleVehicles.fallback) }

    LaunchedEffect(Unit) { state.bootstrap() }

    val openReport: (Vehicle) -> Unit = { vehicle ->
        state.openReport(vehicle) {
            selectedVehicle = vehicle
            navController.navigate(Routes.REPORT)
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.ONBOARDING,
    ) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onSkip = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
                onFinished = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                busy = state.busy,
                error = state.error,
                onBack = { navController.popBackStack() },
                onSignIn = { email, password ->
                    state.signIn(email, password) {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    }
                },
                onProvider = { provider ->
                    state.signInWithProvider(provider) {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    }
                },
                onSignUp = {
                    state.clearError()
                    navController.navigate(Routes.SIGNUP)
                },
            )
        }

        composable(Routes.SIGNUP) {
            SignUpScreen(
                busy = state.busy,
                error = state.error,
                onBack = { navController.popBackStack() },
                onCreated = { name, email, password ->
                    state.signUp(name, email, password) {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                        }
                    }
                },
                onSignIn = { navController.popBackStack() },
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                userName = state.user?.name?.split(" ")?.firstOrNull() ?: "Alex",
                marketplace = state.marketplace,
                recent = state.saved.take(2),
                busy = state.busy,
                error = state.error,
                onAccount = { navController.navigate(Routes.ACCOUNT) },
                onScan = { navController.navigate(Routes.SCANNER) },
                onMarket = { navController.goTab(Routes.MARKET) },
                onSaved = { navController.goTab(Routes.SAVED) },
                onVerify = { query ->
                    state.verify(query) { vehicle ->
                        selectedVehicle = vehicle
                        navController.navigate(Routes.REPORT)
                    }
                },
                onBookObd = { navController.navigate(Routes.OBD) },
                onOpenVehicle = openReport,
            )
        }

        composable(Routes.SCANNER) {
            ShapeScannerScreen(
                scan = state.scan,
                busy = state.busy,
                error = state.error,
                onClose = { navController.popBackStack() },
                onStart = { state.startScan() },
                onStep = { step, image -> state.scanStep(step, image) },
                onComplete = { vehicle ->
                    selectedVehicle = vehicle
                    navController.navigate(Routes.REPORT) {
                        popUpTo(Routes.HOME)
                    }
                },
            )
        }

        composable(Routes.REPORT) {
            val vehicle = state.openedReport ?: selectedVehicle
            VehicleReportScreen(
                vehicle = vehicle,
                saved = state.isSaved(vehicle.vin),
                busy = state.busy,
                onBack = { navController.popBackStack() },
                onToggleSave = { state.toggleSaved(vehicle) },
                onScanAnother = { navController.navigate(Routes.SCANNER) },
                onInspect = {
                    state.resetInspection()
                    navController.navigate(Routes.INSPECT)
                },
            )
        }

        composable(Routes.INSPECT) {
            val vehicle = state.openedReport ?: selectedVehicle
            LaunchedEffect(Unit) { state.loadBodyGuide() }
            BodyInspectionScreen(
                vehicleName = vehicle.name,
                vin = vehicle.vin,
                photoRes = vehicle.image,
                guide = state.bodyGuide,
                inspection = state.inspection,
                busy = state.busy,
                error = state.error,
                onClose = { navController.popBackStack() },
                onLoadGuide = { state.loadBodyGuide() },
                onScan = { panel, image -> state.inspectBody(vehicle.vin, panel, image) },
                onReset = { state.resetInspection() },
            )
        }

        composable(Routes.SAVED) {
            LaunchedEffect(Unit) { state.refreshSaved() }
            SavedVehiclesScreen(
                vehicles = state.saved,
                error = state.error,
                onHome = { navController.goTab(Routes.HOME) },
                onScan = { navController.navigate(Routes.SCANNER) },
                onMarket = { navController.goTab(Routes.MARKET) },
                onAccount = { navController.navigate(Routes.ACCOUNT) },
                onDelete = { vehicle -> state.toggleSaved(vehicle) },
                onOpenVehicle = openReport,
            )
        }

        composable(Routes.OBD) {
            BookObdScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.ACCOUNT) {
            AccountScreen(
                user = state.user,
                onBack = { navController.popBackStack() },
                onSignOut = {
                    state.signOut {
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
            )
        }

        composable(Routes.MARKET) {
            LaunchedEffect(Unit) { state.refreshMarketplace() }
            MarketScreen(
                vehicles = state.marketplace,
                onHome = { navController.goTab(Routes.HOME) },
                onScan = { navController.navigate(Routes.SCANNER) },
                onSaved = { navController.goTab(Routes.SAVED) },
                onAccount = { navController.navigate(Routes.ACCOUNT) },
                onOpenVehicle = openReport,
            )
        }
    }
}
