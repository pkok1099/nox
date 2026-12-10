plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

android {
    namespace = "com.onlasdan.nox"
    compileSdk = 37
    // Minor 2: compose 1.13.1 (update versi atas perintah lint) mensyaratkan
    // compileSdk >= 37.1 (checkDebugAarMetadata); targetSdk tetap 37.
    compileSdkMinor = 2

    lint {
        warningsAsErrors = true
        checkAllWarnings = true
        // ChromeOsAbiSupport dimatikan dengan sengaja: aplikasi ini target
        // arm64-v8a saja (lihat abiFilters di bawah) agar APK tetap di bawah
        // 5 MB dan tanpa emulator x86; perangkat ChromeOS x86_64 memang
        // tidak didukung oleh keputusan desain ini.
        disable += "ChromeOsAbiSupport"
    }

    defaultConfig {
        applicationId = "com.onlasdan.nox.rbplux"
        minSdk = 31
        targetSdk = 37
        versionCode = 2
        versionName = "0.0.2"

        // Hanya arm64-v8a: Android 12+ praktis 64-bit, tanpa emulator x86.
        ndk {
            abiFilters += "arm64-v8a"
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("debugConfig") {
            storeFile = file("$rootDir/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
        release {
            signingConfig = signingConfigs.getByName("debugConfig")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.bouncycastle.bcprov)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.kotlinx.coroutines.test)
}

// AI agents write all code in this repo, so the compiler is the last line
// of defense against hallucinated APIs and fabricated code: every warning
// is an error, and every public declaration must be explicit.
kotlin {
    compilerOptions {
        allWarningsAsErrors.set(true)
        freeCompilerArgs.add("-Xexplicit-api=strict")
        freeCompilerArgs.add("-progressive")
    }
}

ktlint {
    android.set(true)
    ignoreFailures.set(false)
}

detekt {
    config.setFrom(file("$rootDir/config/detekt/detekt.yml"))
    buildUponDefaultConfig = true
    ignoreFailures = false
}
