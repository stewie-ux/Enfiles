package com.enfiles.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Full-screen Material 3 circular avatar cropper (WhatsApp / Discord / Instagram style).
 * Supports pinch-to-zoom, pan, double-tap zoom, 90-degree rotation, and horizontal flip.
 */
@Composable
fun ImageCropDialog(
    imageUri: Uri,
    onCropped: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember(imageUri) { mutableStateOf<Bitmap?>(null) }
    var loadError by remember(imageUri) { mutableStateOf(false) }

    var rotationDegrees by remember { mutableIntStateOf(0) }
    var flipHorizontal by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var isInteracting by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(imageUri) {
        val decoded = withContext(Dispatchers.IO) {
            decodeSourceBitmap(context, imageUri)
        }
        if (decoded != null) {
            sourceBitmap = decoded
        } else {
            loadError = true
        }
    }

    val transformedBitmap = remember(sourceBitmap, rotationDegrees, flipHorizontal) {
        val bmp = sourceBitmap ?: return@remember null
        if (rotationDegrees == 0 && !flipHorizontal) {
            bmp
        } else {
            val matrix = Matrix().apply {
                if (flipHorizontal) postScale(-1f, 1f, bmp.width / 2f, bmp.height / 2f)
                if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
            }
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
        }
    }

    val cropDiameterPx = remember(viewportSize) {
        if (viewportSize == IntSize.Zero) 0f
        else min(viewportSize.width, viewportSize.height) * 0.78f
    }

    val baseScale = remember(transformedBitmap, cropDiameterPx) {
        val bmp = transformedBitmap
        if (bmp == null || cropDiameterPx <= 0f) 1f
        else max(cropDiameterPx / bmp.width.toFloat(), cropDiameterPx / bmp.height.toFloat())
    }

    fun clampOffset(candidate: Offset, currentZoom: Float): Offset {
        val bmp = transformedBitmap ?: return Offset.Zero
        if (cropDiameterPx <= 0f) return Offset.Zero
        val scaledW = bmp.width * baseScale * currentZoom
        val scaledH = bmp.height * baseScale * currentZoom
        val maxX = ((scaledW - cropDiameterPx) / 2f).coerceAtLeast(0f)
        val maxY = ((scaledH - cropDiameterPx) / 2f).coerceAtLeast(0f)
        return Offset(
            x = candidate.x.coerceIn(-maxX, maxX),
            y = candidate.y.coerceIn(-maxY, maxY)
        )
    }

    val gridAlpha by animateFloatAsState(
        targetValue = if (isInteracting) 0.65f else 0.0f,
        animationSpec = tween(180),
        label = "gridAlpha"
    )

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0C0E))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 1. Center Crop Viewport
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 64.dp, bottom = 104.dp)
                    .clipToBounds()
                    .onSizeChanged { viewportSize = it }
                    // Track touch active state on Initial pass so grid shows during any touch/drag
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                isInteracting = event.changes.any { it.pressed }
                            }
                        }
                    }
                    .pointerInput(transformedBitmap, baseScale, cropDiameterPx) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val newZoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                            val newOffset = clampOffset(offset + pan, newZoom)
                            zoom = newZoom
                            offset = newOffset
                        }
                    }
                    .pointerInput(transformedBitmap, baseScale, cropDiameterPx) {
                        detectTapGestures(
                            onDoubleTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (zoom > 1.2f) {
                                    zoom = 1f
                                    offset = Offset.Zero
                                } else {
                                    zoom = 2.5f
                                    offset = clampOffset(offset, 2.5f)
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val bmp = transformedBitmap
                if (loadError) {
                    Text(
                        text = "Couldn't load image",
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodyLarge
                    )
                } else if (bmp == null) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                } else {
                    val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                    val totalScale = baseScale * zoom
                    val primaryRingColor = MaterialTheme.colorScheme.primary

                    // Draw transformed image directly on Canvas for pixel-exact alignment with crop math
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        withTransform({
                            translate(
                                left = size.width / 2f + offset.x,
                                top = size.height / 2f + offset.y
                            )
                            scale(scaleX = totalScale, scaleY = totalScale, pivot = Offset.Zero)
                        }) {
                            drawImage(
                                image = imageBitmap,
                                topLeft = Offset(-bmp.width / 2f, -bmp.height / 2f)
                            )
                        }
                    }

                    // Circular Scrim Overlay + Rule-of-thirds guides
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                    ) {
                        val radius = cropDiameterPx / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)

                        drawRect(color = Color.Black.copy(alpha = 0.68f))

                        drawCircle(
                            color = Color.Transparent,
                            radius = radius,
                            center = center,
                            blendMode = BlendMode.Clear
                        )

                        if (gridAlpha > 0.01f) {
                            val third = (radius * 2f) / 3f
                            val left = center.x - radius
                            val top = center.y - radius
                            val gridColor = Color.White.copy(alpha = gridAlpha)

                            for (i in 1..2) {
                                val x = left + third * i
                                val dx = x - center.x
                                val halfChord = sqrt((radius * radius - dx * dx).coerceAtLeast(0f))
                                drawLine(
                                    color = gridColor,
                                    start = Offset(x, center.y - halfChord),
                                    end = Offset(x, center.y + halfChord),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                            for (i in 1..2) {
                                val y = top + third * i
                                val dy = y - center.y
                                val halfChord = sqrt((radius * radius - dy * dy).coerceAtLeast(0f))
                                drawLine(
                                    color = gridColor,
                                    start = Offset(center.x - halfChord, y),
                                    end = Offset(center.x + halfChord, y),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        }

                        drawCircle(
                            color = if (isInteracting) primaryRingColor else Color.White.copy(alpha = 0.9f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            // 2. Top Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onDismiss,
                    enabled = !isSaving
                ) {
                    MaterialSymbol(
                        name = "close",
                        contentDescription = "Cancel",
                        tint = Color.White
                    )
                }

                Text(
                    text = "Adjust Icon",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )

                Button(
                    onClick = {
                        val bmp = transformedBitmap ?: return@Button
                        if (cropDiameterPx <= 0f || isSaving) return@Button
                        isSaving = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                            val croppedUri = withContext(Dispatchers.IO) {
                                exportCroppedBitmap(
                                    context = context,
                                    bitmap = bmp,
                                    baseScale = baseScale,
                                    zoom = zoom,
                                    offset = offset,
                                    cropDiameterPx = cropDiameterPx
                                )
                            }
                            isSaving = false
                            if (croppedUri != null) {
                                onCropped(croppedUri)
                            } else {
                                onDismiss()
                            }
                        }
                    },
                    enabled = transformedBitmap != null && !isSaving,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        MaterialSymbol(
                            name = "check",
                            contentDescription = null,
                            size = 18.dp,
                            weight = 500
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Done", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // 3. Minimal Bottom Control Pill (Rotate, Flip, Center, Reset)
            Surface(
                shape = CircleShape,
                color = Color(0xFF1C1E22),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CropToolButton(
                        symbolName = "rotate_right",
                        label = "Rotate",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            rotationDegrees = (rotationDegrees + 90) % 360
                            zoom = 1f
                            offset = Offset.Zero
                        }
                    )

                    CropToolButton(
                        symbolName = "flip",
                        label = "Flip",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            flipHorizontal = !flipHorizontal
                            offset = Offset(-offset.x, offset.y)
                        }
                    )

                    CropToolButton(
                        symbolName = "center_focus_strong",
                        label = "Center",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            offset = Offset.Zero
                        }
                    )

                    CropToolButton(
                        symbolName = "refresh",
                        label = "Reset",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            rotationDegrees = 0
                            flipHorizontal = false
                            zoom = 1f
                            offset = Offset.Zero
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CropToolButton(
    symbolName: String,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = CircleShape
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            MaterialSymbol(
                name = symbolName,
                contentDescription = label,
                tint = Color.White.copy(alpha = 0.92f),
                size = 20.dp,
                weight = 400
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

private fun decodeSourceBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = max(info.size.width, info.size.height)
            decoder.setTargetSampleSize((longest / 1280).coerceAtLeast(1))
        }
    } catch (e: Exception) {
        null
    }
}

private fun exportCroppedBitmap(
    context: Context,
    bitmap: Bitmap,
    baseScale: Float,
    zoom: Float,
    offset: Offset,
    cropDiameterPx: Float
): Uri? {
    return try {
        val totalScale = baseScale * zoom
        val bmpCenterX = bitmap.width / 2f - offset.x / totalScale
        val bmpCenterY = bitmap.height / 2f - offset.y / totalScale
        val bmpCropSize = cropDiameterPx / totalScale

        val left = (bmpCenterX - bmpCropSize / 2f).toInt().coerceIn(0, bitmap.width - 1)
        val top = (bmpCenterY - bmpCropSize / 2f).toInt().coerceIn(0, bitmap.height - 1)
        val right = (bmpCenterX + bmpCropSize / 2f).toInt().coerceIn(left + 1, bitmap.width)
        val bottom = (bmpCenterY + bmpCropSize / 2f).toInt().coerceIn(top + 1, bitmap.height)

        val outSize = 256
        val output = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            bitmap,
            Rect(left, top, right, bottom),
            RectF(0f, 0f, outSize.toFloat(), outSize.toFloat()),
            paint
        )

        val outFile = File(context.cacheDir, "cropped_icon_${UUID.randomUUID()}.png")
        FileOutputStream(outFile).use { stream ->
            output.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        Uri.fromFile(outFile)
    } catch (e: Exception) {
        null
    }
}
