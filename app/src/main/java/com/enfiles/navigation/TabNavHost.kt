package com.enfiles.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.enfiles.ui.screens.home.HomeScreen
import com.enfiles.ui.screens.settings.SettingsScreen

/** Slide left when going to a tab on the right, slide right otherwise. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabDirection(): SlideDirection {
    val from = bottomTabs.indexOfFirst { it.route == initialState.destination.route }
    val to = bottomTabs.indexOfFirst { it.route == targetState.destination.route }
    return if (to >= from) SlideDirection.Left else SlideDirection.Right
}

@Composable
fun TabNavHost(
    navController: NavHostController,
    onSearchClick: () -> Unit,
    onAddClick: () -> Unit,
    onCredentialClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Tab.Home.route,
        modifier = modifier,
        enterTransition = {
            slideIntoContainer(
                towards = tabDirection(),
                animationSpec = tween(320, easing = FastOutSlowInEasing),
                initialOffset = { fullWidth -> fullWidth / 5 }
            ) + fadeIn(tween(220))
        },
        exitTransition = {
            slideOutOfContainer(
                towards = tabDirection(),
                animationSpec = tween(320, easing = FastOutSlowInEasing),
                targetOffset = { fullWidth -> fullWidth / 5 }
            ) + fadeOut(tween(180))
        }
    ) {
        composable(Tab.Home.route) {
            HomeScreen(
                onSearchClick = onSearchClick,
                onAddClick = onAddClick,
                onCredentialClick = onCredentialClick
            )
        }
        composable(Tab.Settings.route) { SettingsScreen() }
    }
}
