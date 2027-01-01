package com.enfiles.ui.components

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enfiles.ui.viewmodel.VaultViewModel

/**
 * Shows the account's icon if available, otherwise a stylized letter monogram in a perfect circle.
 * [version] should change when the account is edited, so a new icon is reloaded.
 */
@Composable
fun AccountAvatar(
    credentialId: String,
    serviceName: String,
    version: Long,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val activity = LocalActivity.current as ComponentActivity
    val viewModel: VaultViewModel = viewModel(viewModelStoreOwner = activity)

    var icon by remember(credentialId, version) {
        mutableStateOf(viewModel.iconStorage.getCached(credentialId))
    }
    LaunchedEffect(credentialId, version) {
        if (icon == null) {
            icon = viewModel.iconStorage.load(credentialId)
        }
    }

    val colors = gradientFor(serviceName)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center
    ) {
        val loaded = icon
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = null,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            val letter = serviceName.trim().firstOrNull()?.uppercase() ?: "?"
            Text(
                text = letter,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = (size.value * 0.42f).sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White
            )
        }
    }
}

/** Tonal, vibrant pairs of gradient colors for account monograms. */
private fun gradientFor(name: String): List<Color> {
    val palette = listOf(
        listOf(Color(0xFF1E88E5), Color(0xFF1565C0)), // Blue
        listOf(Color(0xFF00897B), Color(0xFF00695C)), // Teal
        listOf(Color(0xFF43A047), Color(0xFF2E7D32)), // Green
        listOf(Color(0xFFFB8C00), Color(0xFFEF6C00)), // Amber/Orange
        listOf(Color(0xFF8E24AA), Color(0xFF6A1B9A)), // Purple
        listOf(Color(0xFFD81B60), Color(0xFFAD1457)), // Pink
        listOf(Color(0xFF3949AB), Color(0xFF283593)), // Indigo
        listOf(Color(0xFF00ACC1), Color(0xFF00838F))  // Cyan
    )
    val index = (name.trim().lowercase().hashCode().toLong() and 0x7fffffffL % palette.size).toInt()
    return palette[index]
}
