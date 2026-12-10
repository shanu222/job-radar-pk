import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

fun prop(name: String, default: String = ""): String =
    (project.findProperty(name) as String?) ?: System.getenv(name.uppercase()) ?: default

android {
    namespace = "com.sustainablesolution360.jobradar"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.sustainablesolution360.jobradar"
        minSdk = 24
        targetSdk = 36
        versionCode = prop("versionCode", "1").toInt()
        versionName = prop("versionName", "1.0.0")

        // The app talks to the same backend as the website, so everything the admin changes
        // (prices, payment accounts, free-for-all switch, users, jobs) shows up here instantly.
        buildConfigField("String", "API_URL", "\"${prop("apiUrl", "https://job-radar-pk-production.up.railway.app")}\"")
        buildConfigField("String", "WEB_URL", "\"${prop("webUrl", "https://job-radar-pk.vercel.app")}\"")
        // Google Cloud → Credentials → Web client ID (the one in the backend's GOOGLE_CLIENT_ID).
        // Empty = the "Continue with Google" button is hidden.
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${prop("googleWebClientId")}\"")
        buildConfigField("String", "SUPPORT_EMAIL", "\"shahnawaz@sustainablesolution360.com\"")
        buildConfigField("String", "SUPPORT_WHATSAPP", "\"923403318127\"")
    }

    // Optional: sign in Gradle when a keystore is supplied (local builds). CI builds are signed afterwards.
    val ksFile = prop("keystoreFile")
    if (ksFile.isNotBlank() && file(ksFile).exists()) {
        signingConfigs {
            create("release") {
                storeFile = file(ksFile)
                storePassword = prop("keystorePassword")
                keyAlias = prop("keyAlias", "jobradar")
                keyPassword = prop("keyPassword", prop("keystorePassword"))
            }
        }
    }

    // play  = Google Play build. Play's Payments policy doesn't allow Easypaisa/JazzCash/bank payment for in-app
    //         features in Pakistan, so this build has no payment form: users who already have Pro get it here.
    // direct = APK shared from the website/WhatsApp, with the in-app Easypaisa/JazzCash/bank payment form.
    flavorDimensions += "store"
    productFlavors {
        create("play") {
            dimension = "store"
            buildConfigField("boolean", "IN_APP_PAYMENTS", "false")
        }
        create("direct") {
            dimension = "store"
            buildConfigField("boolean", "IN_APP_PAYMENTS", "true")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        optIn.add("androidx.compose.material3.ExperimentalMaterial3Api")
        optIn.add("androidx.compose.foundation.ExperimentalFoundationApi")
        optIn.add("androidx.compose.foundation.layout.ExperimentalLayoutApi")
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    val composeBom = platform("androidx.compose:compose-bom:2025.06.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.animation:animation")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.navigation:navigation-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation("androidx.lifecycle:lifecycle-process:2.9.1")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("androidx.work:work-runtime-ktx:2.10.2")
    implementation("androidx.browser:browser:1.8.0")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("io.coil-kt:coil-compose:2.7.0")

    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
}
