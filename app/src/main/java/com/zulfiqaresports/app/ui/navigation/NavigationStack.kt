package com.zulfiqaresports.app.ui.navigation

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

/** A small, saveable navigation history for the app's single-activity Compose UI. */
data class NavigationStack private constructor(val destinations: List<String>) {
    val current: String get() = destinations.lastOrNull() ?: "HOME"

    fun push(destination: String): NavigationStack =
        if (current == destination) this else NavigationStack(destinations + destination)

    fun replaceCurrent(destination: String): NavigationStack =
        NavigationStack((destinations.dropLast(1) + destination).ifEmpty { listOf(destination) })

    fun selectRoot(destination: String): NavigationStack = NavigationStack(listOf(destination))

    fun pop(): NavigationStack =
        if (destinations.size > 1) NavigationStack(destinations.dropLast(1)) else this

    fun rootSelection(rootDestinations: Set<String>, fallback: String = "HOME"): String =
        destinations.lastOrNull { it in rootDestinations } ?: fallback

    fun returnTo(destination: String): NavigationStack {
        val index = destinations.indexOfLast { it == destination }
        return if (index >= 0) NavigationStack(destinations.take(index + 1)) else push(destination)
    }

    companion object {
        fun start(destination: String): NavigationStack = NavigationStack(listOf(destination))

        fun restore(destinations: List<String>): NavigationStack =
            NavigationStack(destinations.filter { it.isNotBlank() }.ifEmpty { listOf("HOME") })

        val Saver: Saver<NavigationStack, Any> = listSaver(
            save = { it.destinations },
            restore = { restore(it) }
        )
    }
}
