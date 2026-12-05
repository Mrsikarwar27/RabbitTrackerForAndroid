package com.example.rabbittracker.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val OUTPUT_SIZE = 512
private const val MAX_ZOOM = 6f

/**
 * Crop area transform model.
 *
 * The bitmap is displayed inside a square viewport of [viewportPx] using
 * [scale] (source pixels -> viewport pixels) and [offset] (the bitmap centre
 * relative to the viewport centre, in viewport pixels). Both the editor drawing
 * and the saved crop are derived from these exact same values, which is what
 * guarantees WYSIWYG.
 */
private fun baseScaleFor(viewportPx: Float, bitmapWidth: Int, bitmapHeight: Int): Float {
    if (viewportPx <= 0f) return 1f
    return max(viewportPx / bitmapWidth.toFloat(), viewportPx / bitmapHeight.toFloat())
}

private fun clampOffsetFor(
    viewportPx: Float,
    scale: Float,
    bitmapWidth: Int,
    bitmapHeight: Int,
    proposed: Offset
): Offset {
    if (viewportPx <= 0f) return Offset.Zero
    val scaledWidth = bitmapWidth * scale
    val scaledHeight = bitmapHeight * scale
    val maxX = max(0f, (scaledWidth - viewportPx) / 2f)
    val maxY = max(0f, (scaledHeight - viewportPx) / 2f)
    return Offset(
        x = proposed.x.coerceIn(-maxX, maxX),
        y = proposed.y.coerceIn(-maxY, maxY)
    )
}

@Composable
fun ProfileCropScreen(
    imageUri: Uri,
    onCancel: () -> Unit,
    onSave: (String) -> Unit
) {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(imageUri) {
        isLoading = true
        bitmap = withContext(Dispatchers.IO) {
            loadOrientedBitmap(context, imageUri)
        }
        isLoading = false
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black
    ) {
        if (isLoading || bitmap == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            CropContent(
                bitmap = bitmap!!,
                onCancel = onCancel,
                onSave = { croppedBitmap ->
                    val savedPath = saveCroppedPhoto(context, croppedBitmap)
                    if (savedPath != null) {
                        ProfileStore.notifyPhotoChanged()
                        onSave(savedPath)
                    } else {
                        onCancel()
                    }
                }
            )
        }
    }
}

@Composable
private fun CropContent(
    bitmap: Bitmap,
    onCancel: () -> Unit,
    onSave: (Bitmap) -> Unit
) {
    val density = LocalDensity.current
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

    var zoom by remember(bitmap) { mutableFloatStateOf(1f) }
    var offset by remember(bitmap) { mutableStateOf(Offset.Zero) }
    var viewportPx by remember(bitmap) { mutableFloatStateOf(0f) }

    fun scaleFor(sizePx: Float): Float =
        baseScaleFor(sizePx, bitmap.width, bitmap.height) * zoom

    fun clampFor(sizePx: Float, proposed: Offset): Offset =
        clampOffsetFor(sizePx, scaleFor(sizePx), bitmap.width, bitmap.height, proposed)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header with a live preview of the final round profile picture.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Crop Profile Photo",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Drag to move, pinch or slide to zoom",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.LightGray
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val previewScale = if (viewportPx > 0f) scaleFor(viewportPx) else 0f
                val previewOffset = if (viewportPx > 0f) {
                    clampOffsetFor(
                        viewportPx,
                        previewScale,
                        bitmap.width,
                        bitmap.height,
                        offset
                    )
                } else {
                    offset
                }
                CropLivePreview(
                    bitmap = bitmap,
                    imageBitmap = imageBitmap,
                    viewportPx = viewportPx,
                    scale = previewScale,
                    offset = previewOffset,
                    size = 72.dp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Preview",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.LightGray
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Large square crop area: as wide as possible (screen width minus the
        // 16 dp side margins) while still fitting the available height.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            val cropSizeDp = minOf(maxWidth, maxHeight)
            val cropPx = with(density) { cropSizeDp.toPx() }

            // Keep the stored transform valid whenever the viewport size changes
            // (rotation, window resize, etc.).
            LaunchedEffect(cropPx) {
                if (cropPx > 0f) {
                    viewportPx = cropPx
                    offset = clampFor(cropPx, offset)
                }
            }

            val scale = scaleFor(cropPx)
            val safeOffset = clampOffsetFor(
                cropPx,
                scale,
                bitmap.width,
                bitmap.height,
                offset
            )

            CropViewport(
                bitmap = bitmap,
                imageBitmap = imageBitmap,
                scale = scale,
                offset = safeOffset,
                modifier = Modifier.size(cropSizeDp),
                onTransform = { centroid, pan, gestureZoom ->
                    val oldScale = scaleFor(cropPx)
                    val newZoom = (zoom * gestureZoom).coerceIn(1f, MAX_ZOOM)
                    val newScale = baseScaleFor(cropPx, bitmap.width, bitmap.height) * newZoom

                    // Zoom around the gesture centroid, then apply the pan.
                    val centre = Offset(cropPx / 2f, cropPx / 2f)
                    val pivot = centroid - centre
                    val ratio = if (oldScale > 0f) newScale / oldScale else 1f
                    var newOffset = pivot - (pivot - offset) * ratio
                    newOffset += pan

                    zoom = newZoom
                    offset = clampOffsetFor(
                        cropPx,
                        newScale,
                        bitmap.width,
                        bitmap.height,
                        newOffset
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Zoom slider.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Zoom", style = MaterialTheme.typography.labelMedium, color = Color.White)
            Spacer(modifier = Modifier.width(12.dp))
            Slider(
                value = zoom,
                onValueChange = { newZoom ->
                    zoom = newZoom
                    if (viewportPx > 0f) {
                        offset = clampOffsetFor(
                            viewportPx,
                            baseScaleFor(viewportPx, bitmap.width, bitmap.height) * newZoom,
                            bitmap.width,
                            bitmap.height,
                            offset
                        )
                    }
                },
                valueRange = 1f..MAX_ZOOM,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Text("Cancel")
            }

            Button(
                onClick = {
                    val size = viewportPx
                    if (size > 0f) {
                        val scale = scaleFor(size)
                        val safe = clampOffsetFor(
                            size,
                            scale,
                            bitmap.width,
                            bitmap.height,
                            offset
                        )
                        onSave(cropSquareBitmap(bitmap, size, scale, safe))
                    }
                },
                enabled = viewportPx > 0f,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Save")
            }
        }
    }
}

@Composable
private fun CropViewport(
    bitmap: Bitmap,
    imageBitmap: ImageBitmap,
    scale: Float,
    offset: Offset,
    modifier: Modifier = Modifier,
    onTransform: (centroid: Offset, pan: Offset, zoom: Float) -> Unit
) {
    val currentOnTransform by rememberUpdatedState(onTransform)
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF141414))
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, gestureZoom, _ ->
                    currentOnTransform(centroid, pan, gestureZoom)
                }
            }
    ) {
        if (scale <= 0f) return@Canvas

        val imageWidth = bitmap.width * scale
        val imageHeight = bitmap.height * scale
        val left = (size.width - imageWidth) / 2f + offset.x
        val top = (size.height - imageHeight) / 2f + offset.y

        // Draw the photo exactly as the transform describes it, keeping the
        // fractional scale/offset. This is the same formula used by
        // cropSquareBitmap below.
        withTransform({
            translate(left, top)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            drawImage(
                image = imageBitmap,
                dstSize = IntSize(bitmap.width, bitmap.height),
                filterQuality = FilterQuality.High
            )
        }

        // Dim everything outside the circular guide; the circle is the future
        // profile picture.
        val circle = Path().apply {
            addOval(Rect(Offset.Zero, Size(size.width, size.height)))
        }
        clipPath(circle, clipOp = ClipOp.Difference) {
            drawRect(Color.Black.copy(alpha = 0.62f))
        }
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = size.width / 2f,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

@Composable
private fun CropLivePreview(
    bitmap: Bitmap,
    imageBitmap: ImageBitmap,
    viewportPx: Float,
    scale: Float,
    offset: Offset,
    size: Dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
            .padding(2.dp)
            .clip(CircleShape)
            .background(Color(0xFF1B1B1B))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (viewportPx <= 0f || scale <= 0f) return@Canvas

            // The preview is the entire crop viewport scaled down uniformly,
            // so it matches the saved square (and therefore the circle) exactly.
            val previewFactor = this.size.width / viewportPx
            val previewScale = scale * previewFactor
            val imageWidth = bitmap.width * previewScale
            val imageHeight = bitmap.height * previewScale
            val left = (this.size.width - imageWidth) / 2f + offset.x * previewFactor
            val top = (this.size.height - imageHeight) / 2f + offset.y * previewFactor

            withTransform({
                translate(left, top)
                scale(previewScale, previewScale, pivot = Offset.Zero)
            }) {
                drawImage(
                    image = imageBitmap,
                    dstSize = IntSize(bitmap.width, bitmap.height),
                    filterQuality = FilterQuality.High
                )
            }
        }
    }
}

/**
 * Single crop calculation used by the editor's Save action.
 *
 * The visible square viewport maps to the source bitmap through `scale` and
 * `offset`; we invert that mapping to get the source rectangle and cut exactly
 * that region. The result is already final: square and 512x512.
 */
private fun cropSquareBitmap(
    bitmap: Bitmap,
    viewportPx: Float,
    scale: Float,
    offset: Offset
): Bitmap {
    val sourceWidth = bitmap.width
    val sourceHeight = bitmap.height
    val maxSquare = min(sourceWidth, sourceHeight)

    val cropSize = (viewportPx / scale)
        .coerceIn(1f, maxSquare.toFloat())
    val centerX = sourceWidth / 2f - offset.x / scale
    val centerY = sourceHeight / 2f - offset.y / scale

    val size = cropSize.roundToInt().coerceIn(1, maxSquare)
    val left = (centerX - size / 2f).roundToInt().coerceIn(0, sourceWidth - size)
    val top = (centerY - size / 2f).roundToInt().coerceIn(0, sourceHeight - size)

    val cropped = Bitmap.createBitmap(bitmap, left, top, size, size)
    return Bitmap.createScaledBitmap(cropped, OUTPUT_SIZE, OUTPUT_SIZE, true)
}

private fun loadOrientedBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        val orientation = readExifOrientation(context, uri)

        // Decode with a generous cap so very large gallery photos do not run
        // out of memory. The editor and the crop both use this same bitmap, so
        // the WYSIWYG guarantee is unaffected.
        val maxDimension = 4096
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds, maxDimension, maxDimension)
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, options)
        } ?: return null

        applyExifOrientation(decoded, orientation)
    } catch (_: Exception) {
        null
    }
}

private fun readExifOrientation(context: Context, uri: Uri): Int {
    return try {
        val stream = context.contentResolver.openInputStream(uri) ?: return ExifInterface.ORIENTATION_NORMAL
        stream.use {
            ExifInterface(it).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }
    } catch (_: Exception) {
        ExifInterface.ORIENTATION_NORMAL
    }
}

private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
            matrix.setRotate(180f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.setRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.setRotate(-90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
        else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

private fun calculateInSampleSize(
    options: BitmapFactory.Options,
    requestedWidth: Int,
    requestedHeight: Int
): Int {
    var sampleSize = 1
    val width = options.outWidth
    val height = options.outHeight
    if (width <= 0 || height <= 0) return sampleSize

    while (width / (sampleSize * 2) >= requestedWidth &&
        height / (sampleSize * 2) >= requestedHeight
    ) {
        sampleSize *= 2
    }
    return sampleSize
}

private fun saveCroppedPhoto(context: Context, bitmap: Bitmap): String? {
    val file = File(context.filesDir, "profile_photo.jpg")
    return try {
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        file.absolutePath
    } catch (_: Exception) {
        null
    }
}
