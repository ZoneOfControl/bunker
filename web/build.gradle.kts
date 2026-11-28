// Веб-версія для iPhone та будь-якого браузера. Правила — зі спільного модуля :shared.
plugins {
    id("org.jetbrains.kotlin.multiplatform")
}

val androidGradle = rootProject.file("app/build.gradle.kts").readText()
val appVersionName = Regex("versionName\\s*=\\s*\"([^\"]+)\"").find(androidGradle)!!.groupValues[1]
val defaultServer = (project.findProperty("bunkerServer") as String?) ?: ""

val genBuildInfo by tasks.registering {
    val out = layout.buildDirectory.dir("buildinfo")
    inputs.property("v", "$appVersionName/$defaultServer")
    outputs.dir(out)
    doLast {
        val f = out.get().file("ua/bunker/game/web/WebBuild.kt").asFile
        f.parentFile.mkdirs()
        f.writeText(
            "package ua.bunker.game.web\n\nobject WebBuild {\n" +
                "    const val VERSION_NAME = \"$appVersionName\"\n" +
                "    const val DEFAULT_SERVER = \"$defaultServer\"\n}\n"
        )
    }
}

kotlin {
    js(IR) {
        browser {
            commonWebpackConfig { outputFileName = "bunker.js" }
        }
        binaries.executable()
    }
    sourceSets {
        jsMain {
            kotlin.srcDir(genBuildInfo)
            dependencies {
                implementation(project(":shared"))
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.1")
            }
        }
    }
}
