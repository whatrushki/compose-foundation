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
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_PROJECT)
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://nexus-external.rustore.ru/repository/maven-rustore-exposed")
        }
    }
}

rootProject.name = "compose-foundation"

include(":foundation-core")
include(":foundation-preferences")
include(":foundation-state")
include(":foundation-ui")
include(":foundation-network")
include(":foundation-updater")
include(":foundation-crash")
include(":foundation-navigation")
include(":foundation-firebase")
include(":foundation-updater-rustore")
include(":foundation-scraper")
include(":foundation-healthcheck")
include(":foundation-delivery")
include(":foundation-auth")
include(":foundation-theming")
include(":compose-foundation")
