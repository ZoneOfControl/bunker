plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Адресу Firebase можна "вшити" в APK: ./gradlew assembleRelease -PbunkerServer=https://...
val defaultServer = (project.findProperty("bunkerServer") as String?) ?: ""

// Збірка для Google Play: ./gradlew bundleRelease -Pplay=true
// У ній немає оновлення через APK — Play оновлює гру сам (правило Google Play).
val playBuild = (project.findProperty("play") as String?) == "true"

// Відкритий ключ ліцензії з Play Console (Монетизація → Налаштування монетизації → «Ліцензування»).
// Не секрет, але й не обов'язковий: якщо його передано (змінна PLAY_LICENSE_KEY або -PplayLicenseKey=…),
// гра перевіряє підпис кожної покупки. Без нього покупки приймаються як їх віддає Google Play.
val playLicenseKey = System.getenv("PLAY_LICENSE_KEY") ?: (project.findProperty("playLicenseKey") as String?) ?: ""

// Crashlytics і Analytics працюють, лише коли поруч лежить google-services.json
// (у GitHub Actions його створює крок збірки із секрету GOOGLE_SERVICES_JSON).
// Без файлу застосунок збирається й працює як раніше, просто без статистики.
val firebaseConfigured = file("google-services.json").exists()
if (firebaseConfigured) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

android {
    namespace = "ua.bunker.game"
    compileSdk = 36
    defaultConfig {
        applicationId = "ua.bunker.game"
        minSdk = 26
        targetSdk = 36
        versionCode = 21
        versionName = "1.21"
        buildConfigField("String", "DEFAULT_SERVER", "\"$defaultServer\"")
        // Android-версія оновлюється лише через Google Play: самооновлення APK вимкнено в усіх збірках.
        buildConfigField("boolean", "SELF_UPDATE", "false")
        buildConfigField("boolean", "FIREBASE", "$firebaseConfigured")
        // Покупки розширень (Google Play Billing) — лише у збірці для Play
        buildConfigField("boolean", "BILLING", "$playBuild")
        buildConfigField("String", "PLAY_LICENSE_KEY", "\"${playLicenseKey.filterNot { it.isWhitespace() }}\"")
    }
    signingConfigs {
        // Паролі не зберігаються в коді: беруться зі змінних середовища
        // (у GitHub Actions — із Secrets) або з ~/.gradle/gradle.properties.
        create("release") {
            fun secret(name: String) = System.getenv(name) ?: (project.findProperty(name) as String?)
            storeFile = file(secret("BUNKER_KEYSTORE_FILE") ?: "bunker.jks")
            storePassword = secret("BUNKER_STORE_PASSWORD")
            keyAlias = secret("BUNKER_KEY_ALIAS") ?: "bunker"
            keyPassword = secret("BUNKER_KEY_PASSWORD") ?: secret("BUNKER_STORE_PASSWORD")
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
    implementation(project(":shared"))
    val bom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(bom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-crashlytics")
    // Firebase/Play тягнуть старий androidx.fragment 1.1.0 — Play Console скаржиться на застарілий SDK
    implementation("androidx.fragment:fragment:1.9.1")
    // Вікно оцінки в Google Play (викликається лише у збірці для Play)
    implementation("com.google.android.play:review:2.0.2")
    // Покупка платних розширень (одноразові товари). Google вимагає Billing Library 8+ з 31.08.2026.
    implementation("com.android.billingclient:billing:8.3.0")
}
