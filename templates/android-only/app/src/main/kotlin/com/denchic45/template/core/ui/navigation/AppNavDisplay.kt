package com.denchic45.template.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.denchic45.template.core.ui.navigation.router.Router
import com.denchic45.template.core.ui.navigation.router.TopLevelRoute
import com.denchic45.template.core.ui.navigation.router.pop
import com.denchic45.template.features.home.HomeScreen
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
data object Home : TopLevelRoute

@Composable
fun AppNavDisplay(router: Router = koinInject()) {
    val state by router.state.collectAsStateWithLifecycle()

    NavDisplay(
        backStack = state.flattenedBackStack,
        onBack = { router.pop() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            entry<Home> {
                HomeScreen()
            }
        }
    )
}
