import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

group = "com.denchic45.template"
version = "1.0-SNAPSHOT"

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}


repositories {
    mavenCentral()
}

tasks.withType<KotlinCompile> {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

kotlin {
    iosArm64()
    iosSimulatorArm64()
    jvm()

    sourceSets {
        commonMain.dependencies {
            api(libs.bundles.ktor.client)
            api(libs.ktor.client.cio)
            api(libs.bundles.arrow)
            api(libs.kotlinx.datetime)
            api(libs.kotlinx.datetime.compat)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}