// Official repositories are the default so the project builds for anyone and in CI.
// If dl.google.com is unreachable on your network, build with -PuseMirror=true
// (or put useMirror=true in your user-level gradle.properties) to resolve
// dependencies from the Aliyun mirrors first.
// NOTE: the flag is read inside each block because pluginManagement is evaluated
// before the rest of this script and cannot see script-level declarations.
pluginManagement {
    val useMirror = providers.gradleProperty("useMirror").getOrElse("false").toBoolean()
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.google.devtools.ksp") {
                useModule("com.google.devtools.ksp:symbol-processing-gradle-plugin:${requested.version}")
            }
        }
    }
    repositories {
        if (useMirror) {
            maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
            maven { url = uri("https://maven.aliyun.com/repository/google") }
            maven { url = uri("https://maven.aliyun.com/repository/central") }
            maven { url = uri("https://maven.aliyun.com/repository/public") }
        }
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    val useMirror = providers.gradleProperty("useMirror").getOrElse("false").toBoolean()
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        if (useMirror) {
            maven { url = uri("https://maven.aliyun.com/repository/google") }
            maven { url = uri("https://maven.aliyun.com/repository/central") }
            maven { url = uri("https://maven.aliyun.com/repository/public") }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "PoolamKoo"
include(":app")
