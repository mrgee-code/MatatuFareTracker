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
import com.google.firebase.auth.FirebaseAuth // <-- 1. Add this import
import com.mrgeecode.matatufaretracker.navigation.AppNavGraph
import com.mrgeecode.matatufaretracker.navigation.Screen
import com.mrgeecode.matatufaretracker.ui.theme.MatatuFareTrackerTheme
import com.mrgeecode.matatufaretracker.util.OnboardingPreferences

class MainActivity : ComponentActivity() {

    private lateinit var auth: FirebaseAuth // <-- 2. Declare FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // 3. Initialize Firebase Auth and sign in anonymously if not already signed in
        auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) {
            auth.signInAnonymously().addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    // Successfully signed in anonymously!
                }
            }
        }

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

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* no-op */ }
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