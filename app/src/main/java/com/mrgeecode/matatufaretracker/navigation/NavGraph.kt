package com.mrgeecode.matatufaretracker.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mrgeecode.matatufaretracker.data.repository.AuthRepository
import com.mrgeecode.matatufaretracker.ui.screens.AddEditRouteScreen
import com.mrgeecode.matatufaretracker.ui.screens.HomeScreen
import com.mrgeecode.matatufaretracker.ui.screens.LoginScreen
import com.mrgeecode.matatufaretracker.ui.screens.OnboardingScreen
import com.mrgeecode.matatufaretracker.ui.screens.ReportFareScreen
import com.mrgeecode.matatufaretracker.ui.screens.RouteDetailScreen
import com.mrgeecode.matatufaretracker.ui.screens.SaccoDirectoryScreen
import com.mrgeecode.matatufaretracker.ui.screens.SaccoRoutesScreen
import com.mrgeecode.matatufaretracker.ui.screens.TripPlannerScreen
import com.mrgeecode.matatufaretracker.util.OnboardingPreferences

private const val ARG_ROUTE_ID = "routeId"
private const val ARG_REPORT_ID = "reportId"
private const val ARG_SACCO_NAME = "saccoName"
private const val NONE = "none"

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding")
    object Login : Screen("login")
    object Home : Screen("home")

    object AddRoute : Screen("add_route") {
        fun createRoute() = "add_route"
    }

    object EditRoute : Screen("edit_route/{$ARG_ROUTE_ID}") {
        fun createRoute(routeId: String) = "edit_route/$routeId"
    }

    object RouteDetail : Screen("route_detail/{$ARG_ROUTE_ID}") {
        fun createRoute(routeId: String) = "route_detail/$routeId"
    }

    object ReportFare : Screen("report_fare/{$ARG_ROUTE_ID}/{$ARG_REPORT_ID}") {
        fun createRoute(routeId: String, reportId: String? = null) =
            "report_fare/$routeId/${reportId ?: NONE}"
    }

    object SaccoDirectory : Screen("sacco_directory") {
        fun createRoute() = "sacco_directory"
    }

    object SaccoRoutes : Screen("sacco_routes/{$ARG_SACCO_NAME}") {
        fun createRoute(saccoName: String) = "sacco_routes/${Uri.encode(saccoName)}"
    }

    object TripPlanner : Screen("trip_planner") {
        fun createRoute() = "trip_planner"
    }
}

@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController(),
    authRepository: AuthRepository = remember { AuthRepository() },
    startDestination: String? = null
) {
    val context = LocalContext.current
    val onboardingPrefs = remember { OnboardingPreferences(context) }

    val initialDestination = remember(startDestination) {
        if (startDestination != null) {
            startDestination
        } else if (!onboardingPrefs.hasSeenOnboarding()) {
            Screen.Onboarding.route
        } else if (authRepository.currentUserId == null) {
            Screen.Login.route
        } else {
            Screen.Home.route
        }
    }

    NavHost(navController = navController, startDestination = initialDestination) {

        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onFinish = {
                    onboardingPrefs.setHasSeenOnboarding(true)
                    val nextDestination = if (authRepository.currentUserId != null) {
                        Screen.Home.route
                    } else {
                        Screen.Login.route
                    }
                    navController.navigate(nextDestination) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onRouteClick = { routeId ->
                    navController.navigate(Screen.RouteDetail.createRoute(routeId)) {
                        launchSingleTop = true
                    }
                },
                onAddRouteClick = {
                    navController.navigate(Screen.AddRoute.createRoute()) {
                        launchSingleTop = true
                    }
                },
                onSaccoDirectoryClick = {
                    navController.navigate(Screen.SaccoDirectory.createRoute()) {
                        launchSingleTop = true
                    }
                },
                onTripPlannerClick = {
                    navController.navigate(Screen.TripPlanner.createRoute()) {
                        launchSingleTop = true
                    }
                },
                onSignOutClick = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.AddRoute.route) {
            AddEditRouteScreen(
                routeId = null,
                onBackClick = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.EditRoute.route,
            arguments = listOf(navArgument(ARG_ROUTE_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val routeId = backStackEntry.arguments?.getString(ARG_ROUTE_ID).orEmpty()
            AddEditRouteScreen(
                routeId = routeId,
                onBackClick = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.RouteDetail.route,
            arguments = listOf(navArgument(ARG_ROUTE_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val routeId = backStackEntry.arguments?.getString(ARG_ROUTE_ID).orEmpty()
            RouteDetailScreen(
                routeId = routeId,
                onBackClick = { navController.popBackStack() },
                onReportFareClick = { rId, reportId ->
                    navController.navigate(Screen.ReportFare.createRoute(rId, reportId)) {
                        launchSingleTop = true
                    }
                },
                onEditRouteClick = { rId ->
                    navController.navigate(Screen.EditRoute.createRoute(rId)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = Screen.ReportFare.route,
            arguments = listOf(
                navArgument(ARG_ROUTE_ID) { type = NavType.StringType },
                navArgument(ARG_REPORT_ID) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val routeId = backStackEntry.arguments?.getString(ARG_ROUTE_ID).orEmpty()
            val reportIdArg = backStackEntry.arguments?.getString(ARG_REPORT_ID)
            val reportId = if (reportIdArg == null || reportIdArg == NONE) null else reportIdArg

            ReportFareScreen(
                routeId = routeId,
                reportId = reportId,
                onBackClick = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }

        composable(Screen.SaccoDirectory.route) {
            SaccoDirectoryScreen(
                onBackClick = { navController.popBackStack() },
                onSaccoClick = { saccoName ->
                    navController.navigate(Screen.SaccoRoutes.createRoute(saccoName)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = Screen.SaccoRoutes.route,
            arguments = listOf(navArgument(ARG_SACCO_NAME) { type = NavType.StringType })
        ) { backStackEntry ->
            val encodedName = backStackEntry.arguments?.getString(ARG_SACCO_NAME).orEmpty()
            SaccoRoutesScreen(
                saccoName = Uri.decode(encodedName),
                onBackClick = { navController.popBackStack() },
                onRouteClick = { routeId ->
                    navController.navigate(Screen.RouteDetail.createRoute(routeId)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.TripPlanner.route) {
            TripPlannerScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}