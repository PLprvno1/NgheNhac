import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val youtubeKey = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("youtube.local.properties"))
        .asText.orNull?.reader()?.use { load(it) }
}.getProperty("youtube.apiKey", "").trim()
require(youtubeKey.matches(Regex("[A-Za-z0-9_-]*"))) { "Invalid YouTube API key format" }

android {
    namespace = "com.example.nghenhac"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.nghenhac"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        javaCompileOptions {
            annotationProcessorOptions {
                arguments += mapOf("room.schemaLocation" to layout.projectDirectory.dir("schemas").asFile.path)
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "YOUTUBE_API_KEY", "\"$youtubeKey\"")
        }
        release {
            buildConfigField("String", "YOUTUBE_API_KEY", "\"\"")
            optimization {
                enable = false
            }
        }
    }
    buildFeatures {
        buildConfig = true
        viewBinding = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    implementation(libs.fragment)
    implementation(libs.recyclerview)
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
