package com.enfiles.ui.screens.lock

import android.content.res.Configuration
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.enfiles.ui.components.MaterialSymbol
import com.enfiles.ui.theme.EnfilesTheme
import com.enfiles.ui.viewmodel.VaultViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val PIN_LENGTH = 4

@Composable
fun LockScreen(
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = LocalActivity.current as? FragmentActivity
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    val isCreating = remember { !viewModel.isPinSet() }
    val biometricEnabled = remember { viewModel.settings.biometricEnabled.value }
    val biometricAvailable = remember {
        !isCreating && biometricEnabled && BiometricAuth.isAvailable(context)
    }

    var createStep by rememberSaveable { mutableIntStateOf(1) } // 1 = first entry, 2 = confirm
    var firstPin by rememberSaveable { mutableStateOf("") }
    var pin by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var errorDotFlash by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    val shakeOffset = remember { Animatable(0f) }
    var errorJob by remember { mutableStateOf<Job?>(null) }

    fun requestKeyboard() {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    fun clearError() {
        errorJob?.cancel()
        error = null
        errorDotFlash = false
        if (shakeOffset.value != 0f) {
            scope.launch { shakeOffset.animateTo(0f, tween(60)) }
        }
    }

    fun triggerErrorFeedback(message: String) {
        errorJob?.cancel()
        error = message
        errorDotFlash = true
        errorJob = scope.launch {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            shakeOffset.snapTo(0f)
            val offsets = listOf(18f, -18f, 12f, -12f, 6f, -6f, 0f)
            for (target in offsets) {
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 42))
            }
            delay(120)
            errorDotFlash = false
        }
    }

    fun showBiometricPrompt() {
        if (activity == null || busy) return
        BiometricAuth.prompt(
            activity = activity,
            onUsePin = { requestKeyboard() }
        ) {
            busy = true
            keyboardController?.hide()
            viewModel.unlockWithBiometric()
        }
    }

    LaunchedEffect(biometricAvailable) {
        if (biometricAvailable) {
            showBiometricPrompt()
        } else {
            delay(100)
            requestKeyboard()
        }
    }

    fun onPinChanged(raw: String) {
        if (busy) return
        val sanitized = raw.filter { it.isDigit() }.take(PIN_LENGTH)
        if (sanitized == pin) return

        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        pin = sanitized
        clearError()

        if (sanitized.length == PIN_LENGTH) {
            if (isCreating) {
                if (createStep == 1) {
                    busy = true
                    scope.launch {
                        delay(110)
                        firstPin = sanitized
                        createStep = 2
                        pin = ""
                        busy = false
                    }
                } else {
                    if (sanitized == firstPin) {
                        busy = true
                        keyboardController?.hide()
                        viewModel.createPin(sanitized)
                    } else {
                        triggerErrorFeedback("PINs didn't match")
                        pin = ""
                        firstPin = ""
                        createStep = 1
                    }
                }
            } else {
                busy = true
                viewModel.unlock(sanitized) {
                    busy = false
                    pin = ""
                    triggerErrorFeedback("Incorrect PIN, try again")
                }
            }
        }
    }

    LockScreenContent(
        isCreating = isCreating,
        createStep = createStep,
        pin = pin,
        error = error,
        errorDotFlash = errorDotFlash,
        shakeOffsetPx = shakeOffset.value,
        biometricAvailable = biometricAvailable,
        focusRequester = focusRequester,
        onPinChanged = ::onPinChanged,
        onSurfaceTap = ::requestKeyboard,
        onBackToCreate = {
            createStep = 1
            firstPin = ""
            pin = ""
            clearError()
            requestKeyboard()
        },
        onBiometricClick = ::showBiometricPrompt,
        modifier = modifier
    )
}

@Composable
private fun LockScreenContent(
    isCreating: Boolean,
    createStep: Int,
    pin: String,
    error: String?,
    errorDotFlash: Boolean,
    shakeOffsetPx: Float,
    biometricAvailable: Boolean,
    focusRequester: FocusRequester,
    onPinChanged: (String) -> Unit,
    onSurfaceTap: () -> Unit,
    onBackToCreate: () -> Unit,
    onBiometricClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = when {
        isCreating && createStep == 1 -> "Create"
        isCreating -> "Confirm"
        else -> "Unlock"
    }

    val statusText = when {
        error != null -> error
        isCreating && createStep == 1 -> "Choose 4 digits"
        isCreating -> "Re-enter to confirm"
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSurfaceTap
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        // Hidden input field
        BasicTextField(
            value = pin,
            onValueChange = onPinChanged,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done
            ),
            singleLine = true,
            cursorBrush = SolidColor(Color.Transparent),
            modifier = Modifier
                .size(1.dp)
                .alpha(0f)
                .focusRequester(focusRequester)
        )

        // Centered PIN content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
//            Surface(
//                shape = CircleShape,
//                color = MaterialTheme.colorScheme.primaryContainer,
//                modifier = Modifier.size(56.dp)
//            ) {
//                Box(contentAlignment = Alignment.Center) {
//                    MaterialSymbol(
//                        name = if (isCreating) "shield" else "lock",
//                        modifier = Modifier.offset(y = (-2).dp),
//                        contentDescription = null,
//                        size = 26.dp,
//                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
//                        weight = 400
//                    )
//                }
//            }
            MaterialSymbol(
                name = if (isCreating) "shield" else "lock",
                modifier = Modifier.offset(y = (-2).dp),
                contentDescription = null,
                size = 26.dp,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                weight = 400
            )

            Spacer(Modifier.height(6.dp))

            AnimatedContent(
                targetState = title,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                },
                label = "LockTitle"
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(28.dp))

            // PIN dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(36.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .offset { IntOffset(shakeOffsetPx.roundToInt(), 0) }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onSurfaceTap
                    )
                    .padding(vertical = 8.dp, horizontal = 12.dp)
            ) {
                repeat(PIN_LENGTH) { index ->
                    PinDot(
                        filled = index < pin.length,
                        isError = errorDotFlash
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Status/error slot
            Box(
                modifier = Modifier.height(20.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = Pair(statusText, error != null),
                    transitionSpec = {
                        fadeIn(tween(150)) togetherWith fadeOut(tween(100))
                    },
                    label = "LockStatus"
                ) { (text, isError) ->
                    if (text != null) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Bottom action
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (biometricAvailable) {
                FilledTonalButton(
                    onClick = onBiometricClick,
                    shape = CircleShape,
                    contentPadding = PaddingValues(
                        horizontal = 20.dp,
                        vertical = 10.dp
                    ),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    MaterialSymbol(
                        name = "lock",
                        contentDescription = null,
                        modifier = Modifier.offset(y = (-2).dp),
                        size = 20.dp,
                        weight = 400
                    )

                    Spacer(Modifier.width(8.dp))

                    Text(
                        text = "Use screen lock",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else if (isCreating && createStep == 2) {
                TextButton(onClick = onBackToCreate) {
                    Text(
                        text = "Start over",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PinDot(
    filled: Boolean,
    isError: Boolean
) {
    val fillColor by animateColorAsState(
        targetValue = when {
            isError -> MaterialTheme.colorScheme.error
            filled -> MaterialTheme.colorScheme.primary
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 120),
        label = "PinDotFill"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> MaterialTheme.colorScheme.error
            filled -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(durationMillis = 120),
        label = "PinDotBorder"
    )
    val scale by animateFloatAsState(
        targetValue = if (filled || isError) 3.15f else 3f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "PinDotScale"
    )

    Box(
        modifier = Modifier
            .size(14.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(fillColor)
            .border(width = 0.3.dp, color = borderColor, shape = CircleShape)
    )
}

@Preview(showBackground = true, name = "Lock - Light")
@Composable
private fun LockScreenLightPreview() {
    EnfilesTheme(darkTheme = false, dynamicColor = false) {
        LockScreenContent(
            isCreating = false,
            createStep = 1,
            pin = "12",
            error = null,
            errorDotFlash = false,
            shakeOffsetPx = 0f,
            biometricAvailable = true,
            focusRequester = remember { FocusRequester() },
            onPinChanged = {},
            onSurfaceTap = {},
            onBackToCreate = {},
            onBiometricClick = {}
        )
    }
}

@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    name = "Lock - Dark"
)
@Composable
private fun LockScreenDarkPreview() {
    EnfilesTheme(darkTheme = true, dynamicColor = false) {
        LockScreenContent(
            isCreating = false,
            createStep = 1,
            pin = "12",
            error = null,
            errorDotFlash = false,
            shakeOffsetPx = 0f,
            biometricAvailable = true,
            focusRequester = remember { FocusRequester() },
            onPinChanged = {},
            onSurfaceTap = {},
            onBackToCreate = {},
            onBiometricClick = {}
        )
    }
}
