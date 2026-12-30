plugins {
    id("template.backend.core")
}

dependencies {
    api(libs.bundles.exposed)
    api(libs.bundles.arrow)
    api(libs.bundles.flyway)
    api(libs.bcrypt)
    api(libs.hikaricp)
    api(libs.postgresql)
    api(libs.bundles.testcontainers.postgresql)
    api(libs.typesafe.config)
    api(libs.koin.core)
    api(libs.kotlinx.datetime)
    api(libs.kotlinx.serialization.json)
    api(libs.ktor.client.core)
    api(libs.ktor.client.content.negotiation)
    api(libs.ktor.serialization.kotlinx.json)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.h2)
    testRuntimeOnly(libs.junit.platform.launcher)
}
