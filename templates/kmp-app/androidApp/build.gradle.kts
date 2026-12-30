plugins {
    id("template.android.application")
    alias(libs.plugins.compose.multiplatform)
}

android {
    namespace = "com.denchic45.template"

    defaultConfig {
        applicationId = "com.denchic45.template"
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    implementation(projects.shared)
    implementation(libs.androidx.activity.compose)
    implementation(libs.bundles.koin.android)
    implementation(libs.bundles.kermit)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
}
