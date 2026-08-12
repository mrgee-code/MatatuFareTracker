plugins {
    alias(libs.plugins.android.application) apply false
    // Note: no org.jetbrains.kotlin.android plugin here — AGP 9.x has
    // built-in Kotlin support and applying it separately conflicts
    // ("Cannot add extension with name 'kotlin', as there is an extension
    // already registered with that name"). The Compose compiler plugin
    // below is unrelated and still required.
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.google.services) apply false
}
