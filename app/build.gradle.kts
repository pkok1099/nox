plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

/**
 * Whether a release keystore is configured.
 *
 * The release build must never fall back to `debugConfig`: its `androiddebugkey`/`android`
 * credentials are public. A missing key is only an error when a release artifact is packaged.
 */
val releaseKeyAvailable: Boolean
    get() = (System.getenv("NOX_RELEASE_KEYSTORE") ?: "").isNotBlank()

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
        // Versi dependency di-pin dan di-update terpisah; cek versi berbasis
        // jaringan tidak dipakai sebagai gate karena memperlambat lintDebug.
        disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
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
        // SECURITY: release builds get their own key, never the debug one. Shipping the debug
        // signing config made the well-known `android`/`androiddebugkey` pair the release
        // identity, so an APK signed with a reproduced debug key installs as an update of this
        // app with access to its saved data.
        create("releaseConfig") {
            val keystorePath = System.getenv("NOX_RELEASE_KEYSTORE") ?: ""
            if (keystorePath.isNotBlank() && file(keystorePath).exists()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("NOX_RELEASE_STORE_PASSWORD") ?: ""
                keyAlias = System.getenv("NOX_RELEASE_KEY_ALIAS") ?: ""
                keyPassword = System.getenv("NOX_RELEASE_KEY_PASSWORD") ?: ""
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
        release {
            // Never debug-signed. The release key comes from the environment; when it is absent
            // the build type has no signing config, and only a task that actually packages a
            // release APK fails (see the check at the end of this script). Throwing here would
            // break assembleDebug, lint, ktlint and detekt for every contributor.
            signingConfig =
                if (releaseKeyAvailable) signingConfigs.getByName("releaseConfig") else null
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
    baseline = file("$rootDir/config/detekt/detekt-baseline.xml")
    buildUponDefaultConfig = true
    ignoreFailures = false
}

tasks.matching { it.name == "packageRelease" || it.name == "packageReleaseBundle" }.configureEach {
    doFirst {
        if (!releaseKeyAvailable) {
            throw GradleException(
                "NOX_RELEASE_KEYSTORE must point at the release keystore to build a release APK.",
            )
        }
    }
}
