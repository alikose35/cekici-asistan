import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Sürüm: -PappVersion=1.2.3 (CI etiketten verir). Yerelde varsayılan 0.0.1.
val appVersion = (findProperty("appVersion") as String?) ?: "0.0.1"
val appVersionCode: Int = run {
    val parts = appVersion.split(".").map { it.toInt() }
    require(parts.size == 3) { "appVersion MAJOR.MINOR.PATCH biçiminde olmalı: $appVersion" }
    val (major, minor, patch) = parts
    require(minor < 100 && patch < 100) { "MINOR ve PATCH 100'den küçük olmalı: $appVersion" }
    major * 10000 + minor * 100 + patch
}

// İmza: önce depo dışındaki anahtara işaret eden signing.properties, yoksa CI ortam değişkenleri.
class SigningValues(val storeFile: String, val storePassword: String, val keyAlias: String, val keyPassword: String)

val signingValues: SigningValues? = run {
    val f = rootProject.file("signing.properties")
    if (f.exists()) {
        val p = Properties().apply { f.inputStream().use { load(it) } }
        SigningValues(
            p.getProperty("storeFile"), p.getProperty("storePassword"),
            p.getProperty("keyAlias"), p.getProperty("keyPassword"),
        )
    } else {
        System.getenv("CA_KEYSTORE_PATH")?.let {
            SigningValues(
                it, System.getenv("CA_KEYSTORE_PASSWORD"),
                System.getenv("CA_KEY_ALIAS"), System.getenv("CA_KEY_PASSWORD"),
            )
        }
    }
}

android {
    namespace = "io.github.alikose35.cekiciasistan"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.alikose35.cekiciasistan"
        minSdk = 33
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersion
    }

    signingConfigs {
        if (signingValues != null) {
            create("release") {
                storeFile = file(signingValues.storeFile)
                storePassword = signingValues.storePassword
                keyAlias = signingValues.keyAlias
                keyPassword = signingValues.keyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
        debug {
            // Debug ve release aynı imzayla birbirinin üstüne kurulabilsin.
            signingConfigs.findByName("release")?.let { signingConfig = it }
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

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
