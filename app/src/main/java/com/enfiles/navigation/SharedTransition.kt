package com.enfiles.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

private const val SEARCH_BAR_KEY = "search_bar"

/**
 * Put this on the fake search bar AND on the real search bar.
 * Compose matches them by key and animates one into the other.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.searchBarSharedBounds(): Modifier {
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalAnimatedVisibilityScope.current ?: return this

    return with(sharedScope) {
        this@searchBarSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = SEARCH_BAR_KEY),
            animatedVisibilityScope = animatedScope,
            boundsTransform = { _, _ ->
                tween<Rect>(durationMillis = 400, easing = FastOutSlowInEasing)
            },
            clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(28.dp))
        )
    }
}