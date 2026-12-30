rootProject.name = "components"

pluginManagement {
    includeBuild("../templates/build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

include(
    ":common",
    ":client-data",
    ":compose",
    ":backend-core",
    ":backend-ktor",
    ":backend-jooby",
)
