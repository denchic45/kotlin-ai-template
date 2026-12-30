package com.denchic45.template.buildlogic

import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.kotlin.dsl.withType
import org.gradle.language.jvm.tasks.ProcessResources

class BackendAppConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("template.backend.core")
        pluginManager.apply("application")
        pluginManager.apply("com.gradleup.shadow")

        tasks.withType<ProcessResources>().configureEach {
            duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        }

        tasks.withType<ShadowJar>().configureEach {
            archiveClassifier.set("all")
            duplicatesStrategy = DuplicatesStrategy.INCLUDE
            mergeServiceFiles()
            exclude("META-INF/*.SF")
            exclude("META-INF/*.DSA")
            exclude("META-INF/*.RSA")
        }
    }
}
