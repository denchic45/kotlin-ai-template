plugins {
    `kotlin-dsl`
}

group = "com.denchic45.template.buildlogic"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

dependencies {
    implementation(libs.gradle.kotlin.plugin)
    implementation(libs.gradle.kotlin.serialization.plugin)
    implementation(libs.gradle.android.plugin)
    implementation(libs.gradle.compose.multiplatform.plugin)
    implementation(libs.gradle.compose.compiler.plugin)
    implementation(libs.gradle.shadow.plugin)
}

gradlePlugin {
    plugins {
        register("kotlinJvm") {
            id = "template.kotlin.jvm"
            implementationClass = "com.denchic45.template.buildlogic.KotlinJvmConventionPlugin"
        }
        register("backendCore") {
            id = "template.backend.core"
            implementationClass = "com.denchic45.template.buildlogic.BackendCoreConventionPlugin"
        }
        register("backendApp") {
            id = "template.backend.app"
            implementationClass = "com.denchic45.template.buildlogic.BackendAppConventionPlugin"
        }
        register("kmpLibrary") {
            id = "template.kmp.library"
            implementationClass = "com.denchic45.template.buildlogic.KmpLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = "template.kmp.compose"
            implementationClass = "com.denchic45.template.buildlogic.KmpComposeConventionPlugin"
        }
        register("androidApplication") {
            id = "template.android.application"
            implementationClass = "com.denchic45.template.buildlogic.AndroidApplicationConventionPlugin"
        }
    }
}
