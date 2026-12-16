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
        // The legacy Xposed API 82 artifact is no longer on api.xposed.info.
        maven { url = uri("https://maven.aliyun.com/repository/public") }
    }
}

rootProject.name = "customlock"
include(":app")
