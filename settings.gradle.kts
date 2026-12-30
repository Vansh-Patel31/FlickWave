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

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "FlickWave"

include(":app")
include(":core:model")
include(":core:designsystem")
include(":core:data")
include(":core:media")
include(":feature:library")
include(":feature:player")
include(":feature:lyrics")
include(":feature:stats")
include(":feature:settings")
