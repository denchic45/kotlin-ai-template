package com.denchic45.template.core.ui.navigation.router

import kotlin.reflect.KClass

interface TabNavigator {
    fun switchTab(tab: TopLevelRoute)
    fun navigate(tab: KClass<out TopLevelRoute>, transform: List<Destination>.() -> List<Destination>): Boolean
    fun updateTabs(transform: Map<KClass<out TopLevelRoute>, List<Destination>>.() -> Map<KClass<out TopLevelRoute>, List<Destination>>)
}
