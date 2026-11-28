plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Адресу Firebase можна "вшити" в APK: ./gradlew assembleRelease -PbunkerServer=https://...
val defaultServer = (project.findProperty("bunkerServer") as String?) ?: ""

android {
    namespace = "ua.bunker.game"
    compileSdk = 35
    defaultConfig {
        applicationId = "ua.bunker.game"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.3"
        buildConfigField("String", "DEFAULT_SERVER", "\"$defaultServer\"")
    }
    signingConfigs {
        create("release") {
            storeFile = file("bunker.jks")
            storePassword = "bunker123"
            keyAlias = "bunker"
            keyPassword = "bunker123"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("release")
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(bom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.core:core-ktx:1.13.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
