plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release builds pass the git tag (e.g. v1.2 or v1.2.1); other builds get "dev"
val tag = System.getenv("VERSION_NAME")?.removePrefix("v")
val parts = tag?.split(".")?.map { it.toInt() }.orEmpty()

android {
    namespace = "com.example.nomedia"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.example.nomedia"
        minSdk = 26
        targetSdk = 35
        // 1.2.1 -> 10201
        versionCode = if (tag == null) 1 else
            parts[0] * 10000 + parts.getOrElse(1) { 0 } * 100 + parts.getOrElse(2) { 0 }
        versionName = tag ?: "dev"
    }
    signingConfigs {
        create("release") {
            // Values come from GitHub Secrets; the keystore is never committed
            System.getenv("KEYSTORE_FILE")?.let { storeFile = file(it) }
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = "nomedia"
            keyPassword = System.getenv("KEYSTORE_PASSWORD")
        }
    }
    buildTypes {
        release { signingConfig = signingConfigs.getByName("release") }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.documentfile:documentfile:1.0.1")
}
