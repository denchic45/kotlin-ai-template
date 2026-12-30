plugins {
    id("template.backend.core")
}

group = "com.denchic45.template"
version = "0.1.0"

dependencies {
    api(libs.bundles.exposed)
    api(libs.bundles.arrow)
    api(libs.bundles.flyway)
    api(libs.hikaricp)
    api(libs.postgresql)
    api(libs.h2)
    api(libs.typesafe.config)
    api(libs.koin.core)
    api(libs.kotlin.logging)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.json)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.bundles.testcontainers.postgresql)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.named<Test>("test") {
    useJUnitPlatform {
        excludeTags("integration")
    }
}

tasks.register<Test>("integrationTest") {
    description = "Runs PostgreSQL integration tests via Testcontainers (requires Docker)."
    group = "verification"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    useJUnitPlatform {
        includeTags("integration")
    }
    shouldRunAfter(tasks.named("test"))
}
