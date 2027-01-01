package com.enfiles.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enfiles.R

/**
 * Renders a variable Google Material Symbols Rounded icon from the bundled variable font.
 *
 * @param name Material Symbols ligature name (e.g., "search", "star", "lock", "content_copy").
 * @param contentDescription Accessibility description; pass null for decorative icons.
 * @param fill 0f for outlined, 1f for filled (can be animated smoothly).
 * @param weight Stroke weight from 100 to 700 (400 is regular).
 * @param grade Grade adjustment from -25 to 200 (0 is default).
 * @param opticalSize Optical size tuning in dp (clamped to 20..48).
 */
@OptIn(ExperimentalTextApi::class)
@Composable
fun MaterialSymbol(
    name: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    fill: Float = 0f,
    weight: Int = 400,
    grade: Int = 0,
    opticalSize: Dp = size
) {
    val clampedFill = fill.coerceIn(0f, 1f)
    val clampedWeight = weight.coerceIn(100, 700)
    val clampedGrade = grade.coerceIn(-25, 200)
    val clampedOpsz = opticalSize.value.coerceIn(20f, 48f)

    val fontFamily = remember(clampedFill, clampedWeight, clampedGrade, clampedOpsz) {
        FontFamily(
            Font(
                resId = R.font.material_symbols_rounded,
                variationSettings = FontVariation.Settings(
                    FontVariation.Setting("FILL", clampedFill),
                    FontVariation.weight(clampedWeight),
                    FontVariation.grade(clampedGrade),
                    FontVariation.opticalSizing(clampedOpsz.sp)
                )
            )
        )
    }

    val iconSp = with(LocalDensity.current) { size.toSp() }

    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(semanticsModifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name,
            color = tint,
            fontFamily = fontFamily,
            fontSize = iconSp,
            lineHeight = iconSp,
            softWrap = false,
            maxLines = 1,
            style = TextStyle(
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                fontFeatureSettings = "liga"
            )
        )
    }
}
