import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

// Версія — та сама, що в Android (одне джерело правди: app/build.gradle.kts)
val androidGradle = rootProject.file("app/build.gradle.kts").readText()
val appVersionCode = Regex("versionCode\\s*=\\s*(\\d+)").find(androidGradle)!!.groupValues[1]
val appVersionName = Regex("versionName\\s*=\\s*\"([^\"]+)\"").find(androidGradle)!!.groupValues[1]
val defaultServer = (project.findProperty("bunkerServer") as String?) ?: ""

// Спільний код беремо прямо з Android-модуля
val sharedFiles = listOf(
    "Avatar.kt",
    "Ui.kt", "Hand.kt", "Tutorial.kt", "Theme.kt", "GameViewModel.kt", "Repo.kt", "Platform.kt",
)
val syncShared by tasks.registering(Sync::class) {
    from(rootProject.file("app/src/main/java")) { sharedFiles.forEach { include("**/$it") } }
    into(layout.buildDirectory.dir("shared"))
}
val genBuildInfo by tasks.registering {
    val out = layout.buildDirectory.dir("buildinfo")
    inputs.property("v", "$appVersionCode/$appVersionName/$defaultServer")
    outputs.dir(out)
    doLast {
        val f = out.get().file("ua/bunker/game/DesktopBuild.kt").asFile
        f.parentFile.mkdirs()
        f.writeText(
            "package ua.bunker.game\n\nobject DesktopBuild {\n" +
                "    const val VERSION_CODE = $appVersionCode\n" +
                "    const val VERSION_NAME = \"$appVersionName\"\n" +
                "    const val DEFAULT_SERVER = \"$defaultServer\"\n}\n"
        )
    }
}
sourceSets.main {
    kotlin.srcDir(syncShared)
    kotlin.srcDir(genBuildInfo)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.8.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.json:json:20240303") // для перевірки оновлень (Platform.kt)
    testImplementation(kotlin("test"))
    testImplementation(compose.desktop.uiTestJUnit4)
}

compose.desktop {
    application {
        mainClass = "ua.bunker.game.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg)
            // Латиницею: так зветься й файл програми всередині .app. Видиму назву «Укриття №17» ставить release.yml
            packageName = "Ukryttia-17"
            packageVersion = appVersionName.split(".").let { (it + listOf("0", "0")).take(3) }.joinToString(".")
            description = "Онлайн-гра «Укриття №17»"
            vendor = "ZoneOfControl"
            modules("java.instrument", "java.prefs", "jdk.unsupported", "java.naming", "jdk.crypto.ec")
            macOS {
                bundleID = "ua.bunker.game"
                dockName = "Укриття №17"
                iconFile.set(project.file("icon.icns"))
                // Мітка «гра»: macOS вмикає Ігровий режим і показує застосунок в «Іграх»
                appCategory = "public.app-category.board-games"
                infoPlist {
                    extraKeysRawXml = """
                        <key>LSSupportsGameMode</key>
                        <true/>
                        <key>NSHighResolutionCapable</key>
                        <true/>
                    """.trimIndent()
                }
            }
        }
    }
}
