package com.enfiles.ui.screens.main

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.enfiles.navigation.TabNavHost
import com.enfiles.ui.components.AppBottomBar

@Composable
fun MainScreen(
    onSearchClick: () -> Unit,
    onAddClick: () -> Unit,
    onCredentialClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabNavController = rememberNavController()
    val backStackEntry by tabNavController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AppBottomBar(
                currentRoute = currentRoute,
                onTabSelected = { tab ->
                    tabNavController.navigate(tab.route) {
                        popUpTo(tabNavController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    ) { innerPadding ->
        TabNavHost(
            navController = tabNavController,
            onSearchClick = onSearchClick,
            onAddClick = onAddClick,
            onCredentialClick = onCredentialClick,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        )
    }
}
