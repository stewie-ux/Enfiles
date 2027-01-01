package com.enfiles

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.enfiles.ui.theme.EnfilesTheme
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.SystemBarStyle
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.fragment.app.FragmentActivity
import com.enfiles.data.settings.ThemeMode
import com.enfiles.navigation.AppNavHost
import com.enfiles.ui.screens.lock.LockScreen
import com.enfiles.ui.viewmodel.VaultViewModel

class MainActivity : FragmentActivity() {

    private val viewModel: VaultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        splashScreen.setOnExitAnimationListener { splashScreenView ->
            val iconView = splashScreenView.iconView
            val rootView = splashScreenView.view

            val fadeOut = ObjectAnimator.ofFloat(rootView, View.ALPHA, 1f, 0f).apply {
                duration = 300L
                interpolator = AccelerateDecelerateInterpolator()
            }
            val scaleX = ObjectAnimator.ofFloat(iconView, View.SCALE_X, 1f, 1.15f).apply {
                duration = 300L
                interpolator = AccelerateDecelerateInterpolator()
            }
            val scaleY = ObjectAnimator.ofFloat(iconView, View.SCALE_Y, 1f, 1.15f).apply {
                duration = 300L
                interpolator = AccelerateDecelerateInterpolator()
            }

            AnimatorSet().apply {
                playTogether(fadeOut, scaleX, scaleY)
                doOnEnd { splashScreenView.remove() }
                start()
            }
        }

        // Hides the app content in the recent apps screen and blocks screenshots.
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        enableEdgeToEdge()
        setContent {
            val themeMode by viewModel.settings.themeMode.collectAsState()
            val dynamicColor by viewModel.settings.dynamicColor.collectAsState()
            val colorTheme by viewModel.settings.colorTheme.collectAsState()
            val chipShapeStyle by viewModel.settings.chipShapeStyle.collectAsState()

            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            EnfilesTheme(
                darkTheme = darkTheme,
                dynamicColor = dynamicColor,
                colorTheme = colorTheme,
                chipShapeStyle = chipShapeStyle
            ) {
                val bgColor = MaterialTheme.colorScheme.background

                // Keep the underlying Android window background and system bar icon colors
                // matched to the active Material 3 theme so transitions never flash white.
                LaunchedEffect(darkTheme, bgColor) {
                    window.setBackgroundDrawable(ColorDrawable(bgColor.toArgb()))
                    enableEdgeToEdge(
                        statusBarStyle = if (darkTheme) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        },
                        navigationBarStyle = if (darkTheme) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        }
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = bgColor
                ) {
                    val isUnlocked by viewModel.isUnlocked.collectAsState()
                    AnimatedContent(
                        targetState = isUnlocked,
                        transitionSpec = {
                            if (targetState) {
                                // Unlocking: Vault scales & fades in cleanly over the lock screen
                                ContentTransform(
                                    targetContentEnter = fadeIn(
                                        animationSpec = tween(260, easing = FastOutSlowInEasing)
                                    ) + scaleIn(
                                        initialScale = 0.96f,
                                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                                    ),
                                    initialContentExit = fadeOut(
                                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                                    ),
                                    targetContentZIndex = 1f
                                )
                            } else {
                                // Locking: Lock screen fades in cleanly while vault settles back
                                ContentTransform(
                                    targetContentEnter = fadeIn(
                                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                                    ),
                                    initialContentExit = fadeOut(
                                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                                    ) + scaleOut(
                                        targetScale = 0.96f,
                                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                                    ),
                                    targetContentZIndex = 1f
                                )
                            }
                        },
                        label = "VaultUnlockTransition"
                    ) { unlocked ->
                        if (unlocked) {
                            AppNavHost()
                        } else {
                            LockScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Rotating the phone also stops the activity, so ignore that case.
        if (!isChangingConfigurations) viewModel.onAppBackgrounded()
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegrounded()
    }
}
