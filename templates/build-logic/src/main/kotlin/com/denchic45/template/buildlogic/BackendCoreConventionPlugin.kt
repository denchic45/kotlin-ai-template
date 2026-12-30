package com.denchic45.template.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project

class BackendCoreConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("template.kotlin.jvm")
        pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
    }
}
