pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "NgheNhac"
include(":app")

// Classroom demo is the default debug configuration; one switch builds the lightweight fallback.
val demoDownloads = providers.gradleProperty("demoDownloads").orNull?.toBooleanStrict() ?: true
val pythonEnabled = providers.gradleProperty("pythonResolver").orNull?.toBooleanStrict() ?: demoDownloads
if (pythonEnabled) include(":pythonresolver")
