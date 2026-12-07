import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.jetbrains.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.google.gms.google.services)
    id("org.jetbrains.kotlin.kapt")
    alias(libs.plugins.google.firebase.crashlytics)
}

// Release AdMob ids come from local.properties or gradle.properties (never committed). Missing = Google test ids + warning.
val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun secretProp(name: String): String? =
    (localProps.getProperty(name) ?: providers.gradleProperty(name).orNull)?.trim()?.takeIf { it.isNotEmpty() }

val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testBannerId = "ca-app-pub-3940256099942544/9214589741"

android {
    namespace = "com.tatav.iwt"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.tatav.iwt"
        minSdk = 26
        targetSdk = 36
        versionCode = 10
        versionName = "2026.12.08"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        debug {
            // Installs next to the Play Store app, so test builds never touch real walk history.
            applicationIdSuffix = ".debug"
            resValue("string", "app_name", "IWT debug")
            // Google's public test ids: safe to click, never earn money.
            manifestPlaceholders["admobAppId"] = testAdmobAppId
            buildConfigField("String", "AD_UNIT_HOME", "\"$testBannerId\"")
            buildConfigField("String", "AD_UNIT_WALK", "\"$testBannerId\"")
        }
        release {
            val appId = secretProp("IWT_ADMOB_APP_ID")
            val home = secretProp("IWT_AD_UNIT_HOME")
            val walk = secretProp("IWT_AD_UNIT_WALK")
            if (appId == null || home == null || walk == null) {
                logger.warn("WARNING: IWT_ADMOB_APP_ID / IWT_AD_UNIT_HOME / IWT_AD_UNIT_WALK missing: release build uses Google TEST ad ids. Do not upload this to Play.")
            }
            manifestPlaceholders["admobAppId"] = appId ?: testAdmobAppId
            buildConfigField("String", "AD_UNIT_HOME", "\"${home ?: testBannerId}\"")
            buildConfigField("String", "AD_UNIT_WALK", "\"${walk ?: testBannerId}\"")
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

    kotlin {
        target {
            compilerOptions {
                optIn.add("kotlin.RequiresOptIn")
                jvmTarget.set(JvmTarget.JVM_17)
            }
        }
    }

    // The in-app language picker (onboarding + Settings) needs every translation on the device.
    // With Play language splits, a non-device language arrives minutes later on Android 13+ and
    // never on Android 12 and older, so Telugu/Japanese showed English text.
    bundle {
        language {
            enableSplit = false
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.1"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat) // per-app language (AppCompatDelegate.setApplicationLocales)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.ui)
    implementation(libs.androidx.material)
    implementation(libs.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.ui.text.google.fonts)

    // Additional libraries
    implementation(libs.androidx.runtime.livedata)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.datastore.preferences)

    // Play Integrity API
    implementation(libs.play.integrity)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)

    // Money: Play Billing, AdMob, consent (UMP)
    implementation(libs.play.billing.ktx)
    implementation(libs.play.services.ads)
    implementation(libs.play.review.ktx)
    implementation(libs.play.app.update.ktx)
    implementation(libs.ump)

    // Testing libraries
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    // Navigation Compose
    implementation(libs.androidx.navigation.compose)

    // Accompanist Pager
    implementation(libs.accompanist.pager)
    implementation(libs.accompanist.pager.indicators)

    // Room dependencies
    implementation(libs.androidx.room.runtime)
    kapt(libs.androidx.room.compiler)
    implementation(libs.androidx.room.ktx)
    implementation(libs.gson)
    
    // QR Code generation
    implementation("com.google.zxing:core:3.5.2")
}
