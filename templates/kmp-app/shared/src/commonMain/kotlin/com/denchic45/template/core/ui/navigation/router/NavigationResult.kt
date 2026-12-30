package com.denchic45.template.core.ui.navigation.router

import kotlinx.serialization.Serializable

sealed interface NavigationResult

@Serializable
data class Confirmed(val confirmed: Boolean) : NavigationResult
