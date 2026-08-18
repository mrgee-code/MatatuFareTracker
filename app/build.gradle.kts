plugins {
    alias(libs.plugins.android.application)
    // Note: no org.jetbrains.kotlin.android plugin — AGP 9.x's built-in
    // Kotlin support handles Kotlin compilation, and applying this plugin
    // separately conflicts with it (duplicate 'kotlin' extension error).
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.mrgeecode.matatufaretracker"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mrgeecode.matatufaretracker"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // No kotlinOptions{} block: that DSL came from the kotlin-android plugin
    // we removed above. Built-in Kotlin reads jvmTarget from compileOptions
    // (set to 17 above) automatically, so nothing else is needed here.

    buildFeatures {
        compose = true
    }
}
// Several Material3 components this app uses (TopAppBar, SwipeToDismissBox)
// are still marked @ExperimentalMaterial3Api. Rather than annotating every
// screen individually with @OptIn, opt the whole module in once here.
kotlin {
    compilerOptions {
        freeCompilerArgs.add("-opt-in=androidx.compose.material3.ExperimentalMaterial3Api")
    }
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.core.splashscreen)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.ui)
    implementation(libs.ui.graphics)
    implementation(libs.ui.tooling.preview)
    implementation(libs.material3)
    implementation(libs.material.icons.extended)
    implementation(libs.navigation.compose)
    debugImplementation(libs.ui.tooling)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.messaging)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.play.services.auth)
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
}
