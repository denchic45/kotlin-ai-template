plugins {
    id("template.kmp.compose")
}

kotlin {
    androidLibrary {
        namespace = "com.denchic45.template.components.compose"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":client-data"))
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.bundles.coil)
            implementation(libs.net.engawapg.zoomable)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
