import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    // TASK 19A: reads app/google-services.json (kept out of git) for Firebase Authentication only.
    alias(libs.plugins.google.services)
}

val youtubeKey = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("youtube.local.properties"))
        .asText.orNull?.reader()?.use { load(it) }
}.getProperty("youtube.apiKey", "").trim()
require(youtubeKey.matches(Regex("[A-Za-z0-9_-]*"))) { "Invalid YouTube API key format" }

val tavilyKey = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("tavily.local.properties"))
        .asText.orNull?.reader()?.use { load(it) }
}.getProperty("tavily.apiKey", "").trim()
require(tavilyKey.matches(Regex("[A-Za-z0-9_-]*"))) { "Invalid Tavily API key format" }

val demoDownloads = providers.gradleProperty("demoDownloads").orNull?.toBooleanStrict() ?: true
// Keep both dependency graphs isolated from legacy incremental APK/D8 state.
layout.buildDirectory.set(layout.projectDirectory.dir(
    if (!demoDownloads && findProject(":pythonresolver") == null) "build-standard" else "build-demo"
))

android {
    namespace = "com.example.nghenhac"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.nghenhac"
        minSdk = 24
        targetSdk = 37
        buildConfigField("boolean", "PYTHON_RESOLVER_ENABLED", (findProject(":pythonresolver") != null).toString())
        buildConfigField("boolean", "YOUTUBE_DIRECT_RESOLVER_ENABLED",
            (findProject(":pythonresolver") != null && (providers.gradleProperty("youtubeDirectResolver").orNull?.toBooleanStrict() ?: demoDownloads)).toString())
        buildConfigField("boolean", "SOUNDCLOUD_DIRECT_RESOLVER_ENABLED",
            (findProject(":pythonresolver") != null && (providers.gradleProperty("soundcloudDirectResolver").orNull?.toBooleanStrict() ?: demoDownloads)).toString())
        // TASK15: native SoundCloud AAC HLS streaming through the embedded resolver (Demo only, opt-out flag).
        buildConfigField("boolean", "SOUNDCLOUD_NATIVE_STREAM_ENABLED",
            (findProject(":pythonresolver") != null && (providers.gradleProperty("soundcloudNativeStream").orNull?.toBooleanStrict() ?: demoDownloads)).toString())
        buildConfigField("boolean", "DEMO_DOWNLOAD_BUILD", demoDownloads.toString())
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
            buildConfigField("String", "TAVILY_API_KEY", "\"$tavilyKey\"")
        }
        release {
            buildConfigField("boolean", "DEMO_DOWNLOAD_BUILD", "false")
            buildConfigField("boolean", "SOUNDCLOUD_DIRECT_RESOLVER_ENABLED", "false")
            buildConfigField("boolean", "SOUNDCLOUD_NATIVE_STREAM_ENABLED", "false")
            buildConfigField("boolean", "YOUTUBE_DIRECT_RESOLVER_ENABLED", "false")
            buildConfigField("boolean", "PYTHON_RESOLVER_ENABLED", "false")
            buildConfigField("String", "YOUTUBE_API_KEY", "\"\"")
            buildConfigField("String", "TAVILY_API_KEY", "\"\"")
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

// Switching conditional Python classpaths must invalidate incremental dex input maps.
val downloadDependencyProfile = if (findProject(":pythonresolver") != null) "python" else "standard"
tasks.configureEach {
    if (name.startsWith("dexBuilder") || name.startsWith("mergeProjectDex")) {
        inputs.property("downloadDependencyProfile", downloadDependencyProfile)
    }
}

dependencies {
    findProject(":pythonresolver")?.let { debugImplementation(it) }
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
    implementation(libs.media3.exoplayer.hls)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
