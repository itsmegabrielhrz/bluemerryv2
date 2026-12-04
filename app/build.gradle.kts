import java.io.File

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val bluemerryUrl = (providers.gradleProperty("BLUEMERRY_URL").orNull ?: "https://bluemerry.my.id")
    .trim().trimEnd('/')
val updateCheckUrl = (providers.gradleProperty("UPDATE_CHECK_URL").orNull ?: "").trim()
val oneSignalAppId = (providers.gradleProperty("ONESIGNAL_APP_ID").orNull ?: "").trim()
val googleWebClientId = (providers.gradleProperty("GOOGLE_WEB_CLIENT_ID").orNull ?: "").trim()
val appVerName = (providers.gradleProperty("APP_VERSION_NAME").orNull ?: "2.9.5").trim().removePrefix("v")
val appVerCode = (providers.gradleProperty("APP_VERSION_CODE").orNull ?: "20905").trim().toIntOrNull() ?: 20905

val releaseStoreFileRaw = (providers.gradleProperty("RELEASE_STORE_FILE").orNull ?: System.getenv("RELEASE_STORE_FILE") ?: "").trim()
val releaseStorePassword = (providers.gradleProperty("RELEASE_STORE_PASSWORD").orNull ?: System.getenv("RELEASE_STORE_PASSWORD") ?: "").trim()
val releaseKeyAlias = (providers.gradleProperty("RELEASE_KEY_ALIAS").orNull ?: System.getenv("RELEASE_KEY_ALIAS") ?: "").trim()
val releaseKeyPassword = (providers.gradleProperty("RELEASE_KEY_PASSWORD").orNull ?: System.getenv("RELEASE_KEY_PASSWORD") ?: "").trim()

fun resolveKeystoreFile(path: String): File? {
    if (path.isBlank()) return null
    val direct = File(path)
    if (direct.isAbsolute && direct.exists()) return direct
    val fromRoot = rootProject.file(path)
    if (fromRoot.exists()) return fromRoot
    val fromApp = file(path)
    if (fromApp.exists()) return fromApp
    return null
}

val resolvedReleaseStoreFile = resolveKeystoreFile(releaseStoreFileRaw)
    ?: rootProject.file("keystore/bluemerry-release.jks").takeIf { it.exists() }
val hasReleaseKeystore = resolvedReleaseStoreFile != null && releaseStorePassword.isNotEmpty() && releaseKeyAlias.isNotEmpty()

android {
    namespace = "id.my.bluemerry.nativeapp"
    compileSdk = 34

    defaultConfig {
        applicationId = "id.my.bluemerry.nativeapp"
        minSdk = 24
        targetSdk = 34
        versionCode = appVerCode
        versionName = appVerName

        buildConfigField("String", "BLUEMERRY_URL", "\"$bluemerryUrl\"")
        buildConfigField("String", "UPDATE_CHECK_URL", "\"$updateCheckUrl\"")
        buildConfigField("String", "ONESIGNAL_APP_ID", "\"$oneSignalAppId\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = resolvedReleaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword.ifEmpty { releaseStorePassword }
                enableV1Signing = true
                enableV2Signing = true
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            // If a permanent release keystore is configured, sign debug with it too
            // so switching between debug & release APKs never causes package conflict
            if (hasReleaseKeystore) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        release {
            isMinifyEnabled = false
            signingConfig = if (hasReleaseKeystore) {
                signingConfigs.getByName("release")
            } else {
                logger.warn("WARNING: RELEASE_STORE_FILE / Keystore secrets not set! Signing release APK with ephemeral debug keystore. Future updates will conflict until a persistent Release Keystore is configured.")
                signingConfigs.getByName("debug")
            }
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
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")
    implementation("androidx.activity:activity-compose:1.9.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("io.coil-kt:coil-svg:2.7.0")
    implementation("io.coil-kt:coil-gif:2.7.0")
    implementation("com.onesignal:OneSignal:5.1.25")
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Native ISO/IEC 18004 QR Code Generator + Camera Scanner
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")

    // Google Sign-In & Register (Android Credential Manager)
    implementation("androidx.credentials:credentials:1.2.2")
    implementation("androidx.credentials:credentials-play-services-auth:1.2.2")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.0")
}
