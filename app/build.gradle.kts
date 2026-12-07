plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.kapt")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "bd.info.saif.store"
    compileSdk = 35

    defaultConfig {
        applicationId = "bd.info.saif.store"
        minSdk = 26
        targetSdk = 35
        // v1 (2026-12-08): first build — shell + M1 vertical slice
        // (seed catalog) + M2 screens. versionCode 1, versionName 1.0.0.
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Only English strings ship (no values-xx resource folders exist),
        // so drop other locales' library resources.
        resConfigs("en")
    }

    buildTypes {
        release {
            // R8 minification + resource shrinking.
            // Unsigned from CI — the parent agent signs the APK afterwards
            // with the user's keystore; no signing config lives in the repo.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        // About screen reads the version from BuildConfig.
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    kapt("androidx.room:room-compiler:$roomVersion")

    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // App icons / screenshots (seed rows have no icon URLs yet — Coil
    // renders the placeholder; real URLs arrive with the Play client).
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Self-update check (public GitHub API) + future Play client transport.
    // NOTE (2026-12-08): Retrofit is deliberately NOT added yet — there is
    // no HTTP client code for Play in v1 (interface + seed impl only), and
    // an unused dependency is dead weight. OkHttp alone serves the
    // SelfUpdateWorker. Add Retrofit when the live Play client lands.
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Google/anonymous tokens live here, never in Room (see data/Prefs.kt).
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
