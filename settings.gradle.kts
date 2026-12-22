pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
        // These historical releases were published to JCenter before its shutdown.
        maven("https://maven.aliyun.com/repository/jcenter") {
            content {
                includeGroup("cc.chenhe")
                includeGroup("me.panpf")
            }
        }
    }
}

include(":common", ":mobile", ":wear")
rootProject.name = "WearGallery"