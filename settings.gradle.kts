rootProject.name = "StreetComplete"

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        // TODO: remove after the next maplibre-compose release. Validates a local build of
        // maplibre-compose main, published with `./gradlew publishToMavenLocal`
        mavenLocal {
            mavenContent { includeGroupAndSubgroups("org.maplibre.compose") }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        // TODO: remove after the next maplibre-compose release. Validates a local build of
        // maplibre-compose main, published with `./gradlew publishToMavenLocal`
        mavenLocal {
            mavenContent { includeGroupAndSubgroups("org.maplibre.compose") }
        }
        mavenCentral()
    }
}

include(":app")
include(":androidApp")
include(":desktopApp")
