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
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // Local builds of maplibre-compose on mln-rs, and of the maplibre-native-ffi it uses, from
        // -Pmaplibre.compose.repository and -Pmaplibre.nativeFfi.repository.
        providers.gradleProperty("maplibre.compose.repository").orNull?.let { repository ->
            exclusiveContent {
                forRepository { maven(repository) }
                filter { includeGroup("org.maplibre.compose") }
            }
        }
        providers.gradleProperty("maplibre.nativeFfi.repository").orNull?.let { repository ->
            exclusiveContent {
                forRepository { maven(repository) }
                filter { includeGroup("org.maplibre.nativeffi") }
            }
        }
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

include(":app")
include(":androidApp")
include(":desktopApp")
