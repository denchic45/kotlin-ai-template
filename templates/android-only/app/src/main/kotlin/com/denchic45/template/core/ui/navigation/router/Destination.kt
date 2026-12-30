package com.denchic45.template.core.ui.navigation.router

import androidx.compose.runtime.Immutable
import androidx.navigation3.runtime.NavKey

interface Destination : NavKey
interface NavDestination : Destination
interface Modal : Destination

@Immutable
interface TopLevelRoute : NavDestination
