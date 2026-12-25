import com.android.build.api.variant.BuildConfigField

plugins {
    alias(libs.plugins.android.app)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.nexalarm.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.nexalarm.app"
        minSdk = 26
        targetSdk = 36

        // Version management: Update both versionCode and versionName together
        // versionCode must be incremented for each release (integer, monotonic increase)
        // versionName should follow Semantic Versioning: MAJOR.MINOR.PATCH[-SUFFIX]
        versionCode = System.getenv("NEXALARM_VERSION_CODE")?.toIntOrNull() ?: 83
        versionName = System.getenv("NEXALARM_VERSION_NAME") ?: "1.2.0-beta.7"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Built-in Kotlin in AGP 9.0+ handles Kotlin compilation automatically.
    // jvmTarget is inherited from compileOptions.targetCompatibility by default.

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    // Build types configuration
    buildTypes {
        debug {
            isDebuggable = true
            // Debug build: no obfuscation, include symbols for crash logs
            configure<com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension> {
                // Debug build 不需要上傳 mapping file（沒有混淆）
                mappingFileUploadEnabled = false
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            isDebuggable = false
        }
    }

    sourceSets.getByName("androidTest").assets.srcDir("$projectDir/schemas")

    // Room schema 匯出路徑（用於追蹤資料庫遷移歷史）
    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
    }
}

androidComponents {
    onVariants { variant ->
        val buildConfigFields = checkNotNull(variant.buildConfigFields) {
            "BuildConfig generation must remain enabled for every variant."
        }
        buildConfigFields.put(
            "IS_PRODUCTION",
            BuildConfigField(
                type = "boolean",
                value = (variant.buildType == "release").toString(),
                comment = "Whether this is the production release build.",
            ),
        )
        buildConfigFields.put(
            "BUILD_TIMESTAMP",
            BuildConfigField(
                type = "String",
                value = "\"${System.currentTimeMillis()}\"",
                comment = "Build configuration timestamp.",
            ),
        )
    }
}


dependencies {
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.activity.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.test.manifest)

    implementation(libs.navigation.compose)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Google Play Billing
    implementation(libs.billing.ktx)

    // Firebase Crashlytics for remote crash reporting (free tier)
    // Initialize via google-services.json (obtained from Firebase Console)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)
    implementation("com.google.firebase:firebase-messaging")

    // LeakCanary for memory leak detection (debug only)
    debugImplementation(libs.leakcanary.android)

    // 加密儲存（保護 JWT token）
    implementation(libs.security.crypto)

    // Chrome Custom Tabs（AI 整合用，取代外部瀏覽器）
    implementation(libs.browser)

    // 背景同步（WorkManager）
    implementation(libs.work.runtime)

    // kotlinx.serialization for Room schema compatibility & ThemePack manifests
    implementation(libs.kotlinx.serialization.json)

    // ThemePack animations & external asset loading (Lottie + Coil GIF/WebP)
    implementation(libs.lottie.compose)
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)

    // Unit tests (JVM — no device needed)
    testImplementation(libs.junit)
    testImplementation(libs.json)

    // Instrumented tests (require a connected device or emulator)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.uiautomator)
    androidTestImplementation(libs.coroutines.test)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation("androidx.room:room-testing:2.6.1")
}
