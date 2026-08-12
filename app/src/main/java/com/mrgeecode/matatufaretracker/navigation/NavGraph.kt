package com.mrgeecode.matatufaretracker.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mrgeecode.matatufaretracker.ui.screens.AddEditRouteScreen
import com.mrgeecode.matatufaretracker.ui.screens.HomeScreen
import com.mrgeecode.matatufaretracker.ui.screens.OnboardingScreen
import com.mrgeecode.matatufaretracker.ui.screens.ReportFareScreen
import com.mrgeecode.matatufaretracker.ui.screens.RouteDetailScreen
import com.mrgeecode.matatufaretracker.ui.screens.SaccoDirectoryScreen
import com.mrgeecode.matatufaretracker.ui.screens.SaccoRoutesScreen
import com.mrgeecode.matatufaretracker.ui.screens.TripPlannerScreen
import com.mrgeecode.matatufaretracker.util.OnboardingPreferences
import androidx.compose.ui.platform.LocalContext

private const val ARG_ROUTE_ID = "routeId"
private const val ARG_REPORT_ID = "reportId"
private const val ARG_SACCO_NAME = "saccoName"
private const val NONE = "none" // sentinel for "no id" since NavType.StringType can't be null

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding")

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

    // reportId is $NONE when creating a new report, or an actual id when editing
    object ReportFare : Screen("report_fare/{$ARG_ROUTE_ID}/{$ARG_REPORT_ID}") {
        fun createRoute(routeId: String, reportId: String? = null) =
            "report_fare/$routeId/${reportId ?: NONE}"
    }

    object SaccoDirectory : Screen("sacco_directory") {
        fun createRoute() = "sacco_directory"
    }

    // SACCO names can contain spaces/punctuation, so they're URL-encoded in the path.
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
    startDestination: String = Screen.Home.route
) {
    val context = LocalContext.current

    NavHost(navController = navController, startDestination = startDestination) {

        // ---------- Onboarding: shown once, before Home, on first launch ----------
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onFinish = {
                    OnboardingPreferences(context).setHasSeenOnboarding(true)
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        // ---------- Home: list of routes (Read) ----------
        composable(Screen.Home.route) {
            HomeScreen(
                onRouteClick = { routeId ->
                    navController.navigate(Screen.RouteDetail.createRoute(routeId))
                },
                onAddRouteClick = {
                    navController.navigate(Screen.AddRoute.createRoute())
                },
                onSaccoDirectoryClick = {
                    navController.navigate(Screen.SaccoDirectory.createRoute())
                },
                onTripPlannerClick = {
                    navController.navigate(Screen.TripPlanner.createRoute())
                }
            )
        }

        // ---------- Add Route (Create) ----------
        composable(Screen.AddRoute.route) {
            AddEditRouteScreen(
                routeId = null,
                onBackClick = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }

        // ---------- Edit Route (Update) ----------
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

        // ---------- Route Detail: route info + its fare reports (Read), entry to Update/Delete ----------
        composable(
            route = Screen.RouteDetail.route,
            arguments = listOf(navArgument(ARG_ROUTE_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val routeId = backStackEntry.arguments?.getString(ARG_ROUTE_ID).orEmpty()
            RouteDetailScreen(
                routeId = routeId,
                onBackClick = { navController.popBackStack() },
                onReportFareClick = { rId, reportId ->
                    navController.navigate(Screen.ReportFare.createRoute(rId, reportId))
                },
                onEditRouteClick = { rId ->
                    navController.navigate(Screen.EditRoute.createRoute(rId))
                }
            )
        }

        // ---------- Report Fare: create a new report, or edit an existing one (Create/Update) ----------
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

        // ---------- SACCO Directory: SACCOs derived from routes (Read) ----------
        composable(Screen.SaccoDirectory.route) {
            SaccoDirectoryScreen(
                onBackClick = { navController.popBackStack() },
                onSaccoClick = { saccoName ->
                    navController.navigate(Screen.SaccoRoutes.createRoute(saccoName))
                }
            )
        }

        // ---------- Routes belonging to one SACCO ----------
        composable(
            route = Screen.SaccoRoutes.route,
            arguments = listOf(navArgument(ARG_SACCO_NAME) { type = NavType.StringType })
        ) { backStackEntry ->
            val encodedName = backStackEntry.arguments?.getString(ARG_SACCO_NAME).orEmpty()
            SaccoRoutesScreen(
                saccoName = Uri.decode(encodedName),
                onBackClick = { navController.popBackStack() },
                onRouteClick = { routeId ->
                    navController.navigate(Screen.RouteDetail.createRoute(routeId))
                }
            )
        }

        // ---------- Multi-leg trip planner ----------
        composable(Screen.TripPlanner.route) {
            TripPlannerScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
