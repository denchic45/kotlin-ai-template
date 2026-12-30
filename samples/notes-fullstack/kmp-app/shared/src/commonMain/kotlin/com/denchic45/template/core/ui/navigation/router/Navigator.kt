package com.denchic45.template.core.ui.navigation.router

interface Navigator {
     fun navigate(transformer: List<Destination>.() -> List<Destination>): Boolean
}
