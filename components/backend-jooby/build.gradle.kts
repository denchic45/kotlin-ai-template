plugins {
    id("template.backend.core")
}

dependencies {
    api(project(":backend-core"))
    api(platform(libs.jooby.bom))
    api(libs.bundles.jooby)
    api(libs.jooby.test)
    api(libs.koin.core)
    api(libs.java.jwt)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
