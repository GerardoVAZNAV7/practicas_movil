// Build file de nivel Proyecto
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    // Plugin de Google Services: lee app/google-services.json
    alias(libs.plugins.google.services) apply false
}
