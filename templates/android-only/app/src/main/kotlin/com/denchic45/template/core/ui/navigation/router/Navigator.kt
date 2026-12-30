package com.denchic45.template.core.ui.navigation.router

interface Navigator {
    fun navigate(transform: List<Destination>.() -> List<Destination>)
}

interface TabNavigator {
    fun switchTab(tab: TopLevelRoute)
    fun navigate(tab: KClass<out TopLevelRoute>, transform: List<Destination>.() -> List<Destination>): Boolean
    fun updateTabs(transform: Map<KClass<out TopLevelRoute>, List<Destination>>.() -> Map<KClass<out TopLevelRoute>, List<Destination>>)
}

private typealias KClass<T> = kotlin.reflect.KClass<T>

fun Navigator.push(destination: Destination) = navigate { this + destination }
fun Navigator.pushNew(destination: Destination) = navigate {
    if (lastOrNull() == destination) this else this + destination
}
fun Navigator.pop() = navigate { if (size > 1) dropLast(1) else this }
fun Navigator.replaceCurrent(destination: Destination) = navigate { dropLast(1) + destination }
fun Navigator.replaceAll(vararg destinations: Destination) = navigate { destinations.toList() }
