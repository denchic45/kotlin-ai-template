plugins {
    id("template.backend.core")
}

dependencies {
    api(project(":backend-core"))
    api(libs.ktor.server.core)
    api(libs.ktor.server.openapi)
    api(libs.ktor.server.swagger)
    api(libs.ktor.server.routing.openapi)
    api(libs.ktor.server.content.negotiation)
    api(libs.ktor.serialization.kotlinx.json)
    api(libs.ktor.server.test.host)
    api(libs.ktor.client.core)
    api(libs.ktor.client.content.negotiation)
    api(libs.koin.ktor)
    api(libs.junit.jupiter)
    testImplementation(libs.kotlin.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}
