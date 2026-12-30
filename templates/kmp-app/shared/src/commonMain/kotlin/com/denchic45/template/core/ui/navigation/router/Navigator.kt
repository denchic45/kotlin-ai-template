package com.denchic45.template.core.ui.navigation.router

interface Navigator {
    fun navigate(transform: List<Destination>.() -> List<Destination>)
}
