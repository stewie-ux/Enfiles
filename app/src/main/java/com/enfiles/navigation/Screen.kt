package com.enfiles.navigation

/** Top-level destinations (root NavHost). */
sealed class Screen(val route: String) {
    data object Main : Screen("main")
    data object Search : Screen("search")

    /** Read-only view of one account. */
    data object Details : Screen("details/{id}") {
        const val ARG_ID = "id"

        fun createRoute(credentialId: String): String = "details/$credentialId"
    }

    /** One form for both adding (no id) and editing (with id). */
    data object AddEdit : Screen("edit?id={id}") {
        const val ARG_ID = "id"

        fun createRoute(credentialId: String? = null): String =
            if (credentialId == null) "edit" else "edit?id=$credentialId"
    }
}

/** Bottom navigation destinations (inner NavHost). */
sealed class Tab(
    val route: String,
    val label: String,
    val symbolName: String
) {
    data object Home : Tab("home", "Home", "home")
    data object Settings : Tab("settings", "Settings", "settings")
}

/** The order here also defines the slide direction when switching tabs. */
val bottomTabs: List<Tab> = listOf(Tab.Home, Tab.Settings)