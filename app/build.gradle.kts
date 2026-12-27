plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.gaens.ferry"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "dev.gaens.ferry"
        minSdk = 24
        targetSdk = 37
        val version = "0.1.0" // x-release-please-version
        versionName = version
        // 1.2.3 is 10203, so every release counts as newer than the ones before it.
        versionCode = version.split(".").fold(0) { code, part -> code * 100 + part.toInt() }
    }

    // Without a key in the environment the release build stays unsigned.
    signingConfigs {
        System.getenv("FERRY_KEYSTORE")?.let { keystore ->
            create("release") {
                storeFile = file(keystore)
                storePassword = System.getenv("FERRY_KEYSTORE_PASSWORD")
                keyAlias = "ferry"
                keyPassword = storePassword
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            optimization {
                enable = true
            }
            proguardFiles("proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    // The engine unpacks its Python and ffmpeg zips from nativeLibraryDir, so they must be extracted.
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
    // One APK per ABI keeps each under 100 MB. Splits can't differ per build type, so x86_64
    // (emulator) is added only when a debug task is requested.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a")
            if (gradle.startParameter.taskNames.any { it.contains("debug", ignoreCase = true) }) {
                include("x86_64")
            }
            isUniversalApk = false
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime)
    implementation(libs.youtubedl.library)
    implementation(libs.youtubedl.ffmpeg)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    implementation(libs.jackson.databind)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.androidx.work.testing)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.espresso)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
