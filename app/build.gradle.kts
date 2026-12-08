plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Налаштування беруться зі змінних оточення (у GitHub Actions — із secrets і variables репозиторію).
fun env(name: String, default: String = ""): String = System.getenv(name)?.takeIf { it.isNotBlank() } ?: default
val versionNum = env("VERSION_CODE", "1").toInt()
val keystoreFile = env("KEYSTORE_FILE")

android {
    namespace = "info.sr8.postachannia"
    compileSdk = 35

    defaultConfig {
        applicationId = "ua.pp.mgroup.postachannia" // так зареєстровано у Firebase
        minSdk = 26
        targetSdk = 35
        versionCode = versionNum
        versionName = "1.0.$versionNum"
        buildConfigField("String", "API_BASE", "\"${env("API_BASE", "https://8sr.info/arm/api/")}\"")
        buildConfigField("String", "FCM_APP_ID", "\"${env("FCM_APP_ID")}\"")
        buildConfigField("String", "FCM_API_KEY", "\"${env("FCM_API_KEY")}\"")
        buildConfigField("String", "FCM_PROJECT_ID", "\"${env("FCM_PROJECT_ID")}\"")
        buildConfigField("String", "FCM_SENDER_ID", "\"${env("FCM_SENDER_ID")}\"")
    }

    signingConfigs {
        create("release") {
            if (keystoreFile.isNotEmpty()) {
                storeFile = file(keystoreFile)
                storePassword = env("KEYSTORE_PASSWORD")
                keyAlias = env("KEY_ALIAS", "postachannia")
                keyPassword = env("KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (keystoreFile.isNotEmpty()) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-messaging")
}
