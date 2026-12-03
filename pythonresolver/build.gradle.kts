import java.util.Properties

plugins {
    id("com.android.library")
    id("com.chaquo.python") version "17.2.0"
}
android {
    namespace = "com.example.nghenhac.python"
    compileSdk = 37
    defaultConfig {
        minSdk = 24
        ndk { abiFilters += listOf("x86_64", "arm64-v8a") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
val resolverLocal = Properties().apply {
    rootProject.file("local.properties").takeIf { it.isFile }?.reader()?.use { load(it) }
}
chaquopy {
    defaultConfig {
        version = "3.12"
        (providers.gradleProperty("resolverBuildPython").orNull ?: resolverLocal.getProperty("resolver.buildPython"))?.let { buildPython(it) }
        pip { install("yt-dlp==2026.11.23") }
    }
}
