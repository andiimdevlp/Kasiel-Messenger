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

rootProject.name = "Kasiel-Messenger"

include(":app")
include(":core:designsystem")
include(":core:network")
include(":core:database")
include(":core:data")
include(":feature:auth")
include(":feature:chat")
include(":feature:conversations")
include(":feature:contacts")
include(":feature:settings")
