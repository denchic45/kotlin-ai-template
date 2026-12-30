plugins {
    id("com.gradleup.shadow")
    application
}

application {
    mainClass.set("com.denchic45.template.backend.ApplicationKt")
}

dependencies {
    implementation(project(":core"))
    implementation(libs.common)

    implementation(platform(libs.jooby.bom))
    implementation(libs.bundles.jooby)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)

    implementation(libs.java.jwt)

    implementation(libs.kotlin.logging)
    implementation(libs.logback.classic)

    testImplementation(kotlin("test"))
    testImplementation("io.jooby:jooby-test")
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.named<ProcessResources>("processResources") {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

val runtimeClasspath = configurations.runtimeClasspath.get()
tasks.shadowJar {
    archiveBaseName.set("app-backend")
    archiveClassifier.set("")
    archiveVersion.set("all")
    manifest {
        attributes["Main-Class"] = "com.denchic45.template.backend.ApplicationKt"
    }

    duplicatesStrategy = DuplicatesStrategy.INCLUDE
    mergeServiceFiles()

    exclude("META-INF/*.SF")
    exclude("META-INF/*.DSA")
    exclude("META-INF/*.RSA")
}

sourceSets {
    main {
        resources {
            srcDirs("src/main/resources", "conf")
        }
    }
}
