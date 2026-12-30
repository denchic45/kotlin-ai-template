plugins {
    id("template.backend.app")
}

group = "com.denchic45.template"
version = "0.1.0"

application {
    mainClass.set("com.denchic45.template.backend.ApplicationKt")
}

dependencies {
    implementation("com.denchic45.template:common:0.1.0")
    implementation("com.denchic45.template:backend-core:0.1.0")
    implementation(platform(libs.jooby.bom))
    implementation(libs.bundles.jooby)
    implementation(libs.logback.classic)
    testImplementation("io.jooby:jooby-test")
    testImplementation(libs.kotlin.test)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
