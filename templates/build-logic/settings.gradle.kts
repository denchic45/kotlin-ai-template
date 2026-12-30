rootProject.name = "build-logic"

pluginManagement {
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
            val catalogFile = file("../../gradle/libs.versions.toml")
                .takeIf { it.exists() }
                ?: file("../gradle/libs.versions.toml")
            from(files(catalogFile))
        }
    }
}
