plugins {
    alias(libs.plugins.androidApplication) apply false
    // AGP 9 compiles Kotlin itself; declared only to pin the Kotlin Gradle plugin version
    alias(libs.plugins.jetbrainsKotlinAndroid) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.googleHilt) apply false
    alias(libs.plugins.googleKsp) apply false
    alias(libs.plugins.serialization) apply false
}
