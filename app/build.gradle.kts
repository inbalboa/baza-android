import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.googleHilt)
    alias(libs.plugins.googleKsp)
    alias(libs.plugins.serialization)
    id("kotlin-parcelize")
}

fun git(vararg args: String) = providers.exec { commandLine("git", *args) }.standardOutput.asText.get().trim()

val commitCount = git("rev-list", "HEAD", "--count").toInt()
// Same string as TAG in the Makefile, so the release tag matches versionName
val commitVersion = "%s.%04d".format(git("log", "-1", "--format=%cd", "--date=format:%Y%m%d"), commitCount)

val keystoreProperties = Properties().apply {
    rootProject.file(".signing/keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

base {
    archivesName = "baza-$commitVersion[${git("rev-parse", "--abbrev-ref", "HEAD")}]"
}

android {
    namespace = "com.github.inbalboa.baza"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.github.inbalboa.baza"
        minSdk = 37
        targetSdk = 37
        versionCode = commitCount
        versionName = commitVersion
    }

    signingConfigs {
        create("release") {
            storeFile = keystoreProperties.getProperty("storeFile")?.let { file(it) }
            storePassword = keystoreProperties.getProperty("storePassword")
            keyAlias = keystoreProperties.getProperty("keyAlias")
            keyPassword = keystoreProperties.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isShrinkResources = true
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
    androidResources {
        localeFilters += listOf("en", "uk")
        generateLocaleConfig = true
    }
    packaging {
        resources {
            // JGit's Eclipse bundle metadata
            excludes += "/plugin.properties"
        }
    }
}

kotlin {
    compilerOptions {
        extraWarnings.set(true)
    }
}

dependencies {
    implementation(libs.jgit)

    implementation(libs.androidx.documentfile)
    implementation(libs.kotlinx.serialization)

    implementation(libs.commonmark.ext.ins)
    implementation(libs.commonmark.ext.task.list.items)
    implementation(libs.commonmark.ext.gfm.strikethrough)
    implementation(libs.commonmark.ext.gfm.tables)
    implementation(libs.commonmark.ext.yaml.front.matter)
    implementation(libs.commonmark)
    implementation(libs.markdown.renderer.m3)
    implementation(libs.markdown.renderer.code)
    implementation(libs.maradona.material3)

    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    ksp(libs.google.hilt.compiler)
    // Hilt 2.61 reads Kotlin metadata up to 2.4; lets it read what Kotlin 2.5 writes. Drop once Hilt catches up.
    ksp(libs.kotlin.metadata.jvm)
    implementation(libs.google.hilt)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive)
    implementation(libs.androidx.compose.material3.adaptive.layout)
    implementation(libs.androidx.compose.material3.adaptive.navigation)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(libs.androidx.browser)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.appcompat)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
