// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    // Procesa app/google-services.json (sesión 5, Código 1)
    alias(libs.plugins.google.services) apply false
}