rootProject.name = "Al-Kitab"

include(":shared")
if (providers.gradleProperty("alkitabPlatform").orNull != "ios") {
    include(":app")
    include(":peacedesign")
}

pluginManagement {
    repositories {
        google()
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
