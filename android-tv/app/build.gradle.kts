plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.martinstroetinga.radiomixer.tv"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.martinstroetinga.radiomixer.tv"
        minSdk = 24
        targetSdk = 34
        versionCode = 67
        versionName = "6.7"
    }

    signingConfigs {
        create("release") {
            val ksPath = System.getenv("TV_KEYSTORE_PATH")
            if (!ksPath.isNullOrBlank()) {
                storeFile = file(ksPath)
                storePassword = System.getenv("TV_KEYSTORE_PASS") ?: "radiomixer2026"
                keyAlias = System.getenv("TV_KEY_ALIAS") ?: "radiomixertv"
                keyPassword = System.getenv("TV_KEY_PASS") ?: "radiomixer2026"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            val ksPath = System.getenv("TV_KEYSTORE_PATH")
            signingConfig = if (!ksPath.isNullOrBlank()) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
}
