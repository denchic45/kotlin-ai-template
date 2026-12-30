plugins {
    id("template.kmp.library")
    alias(libs.plugins.kotlin.serialization)
}

group = "com.denchic45.template"
version = "0.1.0"

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.arrow.core)
            api(libs.kotlinx.serialization.json)
            api(libs.kotlinx.datetime)
            api(libs.ktor.client.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
