package com.enfiles.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.enfiles.ui.screens.details.DetailsScreen
import com.enfiles.ui.screens.edit.AddEditScreen
import com.enfiles.ui.screens.main.MainScreen
import com.enfiles.ui.screens.search.SearchScreen

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    SharedTransitionLayout(
        modifier = modifier.background(MaterialTheme.colorScheme.background)
    ) {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavHost(
                navController = navController,
                startDestination = Screen.Main.route,
                enterTransition = {
                    slideInHorizontally(tween(350, easing = FastOutSlowInEasing)) { it / 4 } +
                            fadeIn(tween(250))
                },
                exitTransition = {
                    slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 6 } +
                            scaleOut(targetScale = 0.96f, animationSpec = tween(300)) +
                            fadeOut(tween(200))
                },
                popEnterTransition = {
                    slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 6 } +
                            scaleIn(initialScale = 0.96f, animationSpec = tween(300)) +
                            fadeIn(tween(250))
                },
                popExitTransition = {
                    slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 4 } +
                            fadeOut(tween(200))
                }
            ) {
                composable(
                    route = Screen.Main.route,
                    exitTransition = {
                        if (targetState.destination.route == Screen.Search.route) {
                            fadeOut(tween(250))
                        } else {
                            slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 6 } +
                                    scaleOut(targetScale = 0.96f, animationSpec = tween(300)) +
                                    fadeOut(tween(200))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Search.route) {
                            fadeIn(tween(250))
                        } else {
                            slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 6 } +
                                    scaleIn(initialScale = 0.96f, animationSpec = tween(300)) +
                                    fadeIn(tween(250))
                        }
                    }
                ) {
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@composable) {
                        MainScreen(
                            onSearchClick = { navController.navigate(Screen.Search.route) },
                            onAddClick = { navController.navigate(Screen.AddEdit.createRoute()) },
                            onCredentialClick = { id ->
                                navController.navigate(Screen.Details.createRoute(id))
                            }
                        )
                    }
                }

                composable(
                    route = Screen.Search.route,
                    enterTransition = { fadeIn(tween(250)) },
                    exitTransition = { fadeOut(tween(200)) },
                    popEnterTransition = { fadeIn(tween(250)) },
                    popExitTransition = { fadeOut(tween(200)) }
                ) {
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@composable) {
                        SearchScreen(
                            onBack = { navController.popBackStack() },
                            onCredentialClick = { id ->
                                navController.navigate(Screen.Details.createRoute(id))
                            }
                        )
                    }
                }

                composable(
                    route = Screen.Details.route,
                    arguments = listOf(
                        navArgument(Screen.Details.ARG_ID) { type = NavType.StringType }
                    ),
                    enterTransition = {
                        slideInHorizontally(tween(350, easing = FastOutSlowInEasing)) { it / 4 } +
                                fadeIn(tween(250))
                    },
                    exitTransition = {
                        slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 6 } +
                                fadeOut(tween(200))
                    },
                    popEnterTransition = {
                        slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 6 } +
                                fadeIn(tween(250))
                    },
                    popExitTransition = {
                        slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 4 } +
                                fadeOut(tween(200))
                    }
                ) { backStackEntry ->
                    val id = backStackEntry.arguments?.getString(Screen.Details.ARG_ID)
                    if (id != null) {
                        DetailsScreen(
                            credentialId = id,
                            onBack = { navController.popBackStack() },
                            onEdit = { editId ->
                                navController.navigate(Screen.AddEdit.createRoute(editId))
                            }
                        )
                    }
                }

                composable(
                    route = Screen.AddEdit.route,
                    arguments = listOf(
                        navArgument(Screen.AddEdit.ARG_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    ),
                    enterTransition = {
                        slideInVertically(tween(350, easing = FastOutSlowInEasing)) { it / 4 } +
                                fadeIn(tween(250))
                    },
                    exitTransition = {
                        slideOutVertically(tween(250, easing = FastOutSlowInEasing)) { it / 4 } +
                                fadeOut(tween(200))
                    },
                    popEnterTransition = {
                        fadeIn(tween(250))
                    },
                    popExitTransition = {
                        slideOutVertically(tween(250, easing = FastOutSlowInEasing)) { it / 4 } +
                                fadeOut(tween(200))
                    }
                ) { backStackEntry ->
                    AddEditScreen(
                        credentialId = backStackEntry.arguments?.getString(Screen.AddEdit.ARG_ID),
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
