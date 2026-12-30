package com.denchic45.template.core.ui.navigation.router

import com.denchic45.template.core.util.NavLogger
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlin.reflect.KClass

class Router(initialTab: TopLevelRoute) : Navigator, TabNavigator {
    private val _state = MutableStateFlow(
        NavigationState(
            tabStacks = mapOf(initialTab::class to listOf<Destination>(initialTab)),
            currentTab = initialTab::class
        )
    )
    val state: StateFlow<NavigationState<Destination>> = _state.asStateFlow()

    private val _scrollToTopEvent = Channel<KClass<out TopLevelRoute>>(Channel.BUFFERED)
    val scrollToTopEvent: Flow<KClass<out TopLevelRoute>> = _scrollToTopEvent.receiveAsFlow()

    private val resultChannels = mutableMapOf<KClass<out NavigationResult>, Channel<NavigationResult?>>()

    override fun navigate(transform: List<Destination>.() -> List<Destination>) {
        navigate(_state.value.currentTab, transform)
    }

    override fun navigate(
        tab: KClass<out TopLevelRoute>,
        transform: List<Destination>.() -> List<Destination>
    ): Boolean {
        var changed = false
        _state.update { current ->
            val currentStack = current.tabStacks[tab].orEmpty()
            val newStack = currentStack.transform()
            if (newStack != currentStack) {
                changed = true
                NavLogger.d { "Stack updated for ${tab.simpleName}: ${newStack.map { it::class.simpleName }}" }
                current.copy(tabStacks = current.tabStacks + (tab to newStack))
            } else {
                current
            }
        }
        return changed
    }

    override fun switchTab(tab: TopLevelRoute) {
        val current = _state.value
        if (current.currentTab == tab::class) {
            _scrollToTopEvent.trySend(tab::class)
            return
        }
        NavLogger.d { "Switching tab to ${tab::class.simpleName}" }
        _state.update { state ->
            val stacks = if (state.tabStacks.containsKey(tab::class)) {
                state.tabStacks
            } else {
                state.tabStacks + (tab::class to listOf(tab))
            }
            state.copy(tabStacks = stacks, currentTab = tab::class)
        }
    }

    override fun updateTabs(
        transform: Map<KClass<out TopLevelRoute>, List<Destination>>.() -> Map<KClass<out TopLevelRoute>, List<Destination>>
    ) {
        _state.update { current -> current.copy(tabStacks = current.tabStacks.transform()) }
    }

    fun sendResult(result: NavigationResult) {
        resultChannels[result::class]?.trySend(result)
    }

    fun popWithResult(result: NavigationResult) {
        sendResult(result)
        pop()
    }

    suspend fun <T : NavigationResult> receiveResult(klass: KClass<T>): T? {
        val channel = resultChannels.getOrPut(klass) { Channel(Channel.CONFLATED) }
        return try {
            @Suppress("UNCHECKED_CAST")
            channel.receive() as? T
        } finally {
            resultChannels.remove(klass)
        }
    }

    suspend inline fun <reified T : NavigationResult> receiveResult(): T? =
        receiveResult(T::class)
}
