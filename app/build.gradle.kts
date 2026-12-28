import com.android.build.api.variant.BuildConfigField

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "io.github.zemalay.mrrobot"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "io.github.zemalay.mrrobot"
        minSdk = 26
        targetSdk = 37
        versionCode = 11
        versionName = "0.11.0"
        // Benchmarks raise this to test a full page; 0 shows only real apps
        buildConfigField("int", "PAD_ENTRIES", "0")
    }

    // The key lives outside the repo. Without it the release build is unsigned.
    val signing = listOf("STORE_FILE", "STORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD")
        .map { providers.gradleProperty("MRROBOT_$it").orNull }
    if (signing.all { it != null }) {
        signingConfigs.create("release") {
            storeFile = file(signing[0]!!)
            storePassword = signing[1]
            keyAlias = signing[2]
            keyPassword = signing[3]
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Measured builds get their own ID, so they never replace the daily app or its data
androidComponents {
    onVariants { variant ->
        if (variant.buildType in setOf("benchmarkRelease", "nonMinifiedRelease")) {
            variant.applicationId = "io.github.zemalay.mrrobot.bench"
        }
        if (variant.buildType == "benchmarkRelease") {
            variant.buildConfigFields?.put("PAD_ENTRIES", BuildConfigField("int", "200", null))
        }
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.foundation)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.compose)
    implementation(libs.profileinstaller)
    implementation(libs.serialization.json)
    testImplementation(libs.junit)
    baselineProfile(project(":baselineprofile"))
}
