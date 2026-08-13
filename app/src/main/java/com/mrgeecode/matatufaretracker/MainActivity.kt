package com.mrgeecode.matatufaretracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.mrgeecode.matatufaretracker.data.repository.AuthRepository
import com.mrgeecode.matatufaretracker.navigation.AppNavGraph
import com.mrgeecode.matatufaretracker.navigation.Screen
import com.mrgeecode.matatufaretracker.ui.theme.MatatuFareTrackerTheme
import com.mrgeecode.matatufaretracker.util.OnboardingPreferences

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Must be called before super.onCreate()/setContent() per the SplashScreen API contract.
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Read synchronously here (SharedPreferences, not a suspend call) so the
        // correct start destination is known before the first frame — avoids a
        // Home->Onboarding flash on first launch.
        val hasSeenOnboarding = OnboardingPreferences(this).hasSeenOnboarding()
        val startDestination = if (hasSeenOnboarding) Screen.Home.route else Screen.Onboarding.route

        setContent {
            MatatuFareTrackerApp(startDestination = startDestination)
        }
    }
}

@Composable
fun MatatuFareTrackerApp(startDestination: String = Screen.Home.route) {
    val context = LocalContext.current

    // Anonymous sign-in so every fare report/route write has a valid userId.
    // No UI needed — this is a one-time background call per app session.
    LaunchedEffect(Unit) {
        try {
            AuthRepository().ensureSignedIn()
        } catch (e: Exception) {
            // Swallowed deliberately — an auth failure at startup shouldn't crash the app
        }
    }

    // Android 13+ requires runtime permission before notifications (favorite-route
    // fare alerts) can actually be shown. Manifest declares the permission; this
    // is the required runtime prompt.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* no-op either way — notifications simply won't show if denied */ }
    )
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    MatatuFareTrackerTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            AppNavGraph(startDestination = startDestination)
        }
    }
}
