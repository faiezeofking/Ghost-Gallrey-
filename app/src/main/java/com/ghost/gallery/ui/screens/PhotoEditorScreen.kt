package com.ghost.gallery.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.Typeface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.ghost.gallery.R
import com.ghost.gallery.data.MediaItemModel
import com.ghost.gallery.data.MediaRepository
import com.ghost.gallery.ui.components.ColorSwatchRow
import com.ghost.gallery.ui.theme.GhostPalettes
import com.ghost.gallery.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class InkStroke(
    val points: List<Offset>,
    val color: Int,
    val widthFraction: Float
)

private data class TextOverlay(
    val text: String,
    val x: Float,
    val y: Float,
    val sizeFraction: Float,
    val color: Int,
    val bold: Boolean,
    val fontIndex: Int
)

private data class PhotoFilter(
    val name: String,
    val matrix: FloatArray
)

private enum class PhotoTool(val label: String, val icon: ImageVector) {
    FILTER("Filters", Icons.Rounded.AutoFixHigh),
    ADJUST("Adjust", Icons.Rounded.Tune),
    GRADING("Grading", Icons.Rounded.ColorLens),
    DRAW("Draw", Icons.Rounded.Brush),
    TEXT("Text", Icons.Rounded.TextFields),
    CROP("Crop", Icons.Rounded.Crop)
}

private val EditorFontNames = listOf("Default", "Grotesk", "Sans", "Serif", "Mono", "Script")

private fun composeFontFamily(index: Int): FontFamily = when (index) {
    1 -> SpaceGroteskFamily
    2 -> FontFamily.SansSerif
    3 -> FontFamily.Serif
    4 -> FontFamily.Monospace
    5 -> FontFamily.Cursive
    else -> FontFamily.Default
}

private fun androidTypeface(context: Context, index: Int, bold: Boolean): Typeface {
    val style = if (bold) Typeface.BOLD else Typeface.NORMAL
    val base = when (index) {
        1 -> ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.SANS_SERIF
        2 -> Typeface.SANS_SERIF
        3 -> Typeface.SERIF
        4 -> Typeface.MONOSPACE
        5 -> Typeface.create("cursive", Typeface.NORMAL)
        else -> Typeface.DEFAULT
    }
    return Typeface.create(base, style)
}

private fun contrastMatrixArray(c: Float): FloatArray = floatArrayOf(
    c, 0f, 0f, 0f, 128f * (1f - c),
    0f, c, 0f, 0f, 128f * (1f - c),
    0f, 0f, c, 0f, 128f * (1f - c),
    0f, 0f, 0f, 1f, 0f
)

private val PhotoFilters = listOf(
    PhotoFilter(
        "Original",
        floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    PhotoFilter("B&W", AndroidColorMatrix().apply { setSaturation(0f) }.array),
    PhotoFilter("Vivid", AndroidColorMatrix().apply { setSaturation(1.6f) }.array),
    PhotoFilter(
        "Warm",
        floatArrayOf(
            1.1f, 0f, 0f, 0f, 15f,
            0f, 1f, 0f, 0f, 5f,
            0f, 0f, 0.85f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    PhotoFilter(
        "Cool",
        floatArrayOf(
            0.9f, 0f, 0f, 0f, -10f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1.15f, 0f, 15f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    PhotoFilter(
        "Vintage",
        floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    PhotoFilter(
        "Fade",
        floatArrayOf(
            0.85f, 0f, 0f, 0f, 30f,
            0f, 0.85f, 0f, 0f, 30f,
            0f, 0f, 0.85f, 0f, 30f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    PhotoFilter(
        "Noir",
        AndroidColorMatrix().apply {
            setSaturation(0f)
            postConcat(AndroidColorMatrix(contrastMatrixArray(1.32f)))
        }.array
    ),
    PhotoFilter(
        "Neon",
        floatArrayOf(
            1.12f, 0f, 0.28f, 0f, 0f,
            0f, 0.85f, 0.22f, 0f, 0f,
            0.28f, 0f, 1.42f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private fun buildCombinedMatrix(
    filterIndex: Int,
    brightness: Float,
    contrast: Float,
    saturation: Float,
    warmth: Float,
    redGain: Float,
    greenGain: Float,
    blueGain: Float,
    gradeColorArgb: Int,
    gradeIntensity: Float
): FloatArray {
    val matrix = AndroidColorMatrix(PhotoFilters[filterIndex].matrix)
    matrix.postConcat(AndroidColorMatrix().apply { setSaturation(saturation) })
    val offset = 128f * (1f - contrast) + brightness * 255f
    matrix.postConcat(
        AndroidColorMatrix(
            floatArrayOf(
                contrast * redGain, 0f, 0f, 0f, offset + warmth * 30f,
                0f, contrast * greenGain, 0f, 0f, offset,
                0f, 0f, contrast * blueGain, 0f, offset - warmth * 30f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    if (gradeIntensity > 0.001f) {
        val t = gradeIntensity.coerceIn(0f, 0.8f)
        val inv = 1f - t
        val tr = android.graphics.Color.red(gradeColorArgb).toFloat()
        val tg = android.graphics.Color.green(gradeColorArgb).toFloat()
        val tb = android.graphics.Color.blue(gradeColorArgb).toFloat()
        matrix.postConcat(
            AndroidColorMatrix(
                floatArrayOf(
                    inv, 0f, 0f, 0f, tr * t,
                    0f, inv, 0f, 0f, tg * t,
                    0f, 0f, inv, 0f, tb * t,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    return matrix.array
}

private fun decodeEditableBitmap(context: Context, uri: Uri): Bitmap {
    val source = ImageDecoder.createSource(context.contentResolver, uri)
    return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val longest = maxOf(info.size.width, info.size.height)
        if (longest > 2200) {
            val scale = 2200f / longest
            decoder.setTargetSize(
                (info.size.width * scale).toInt().coerceAtLeast(1),
                (info.size.height * scale).toInt().coerceAtLeast(1)
            )
        }
    }
}

private fun createThumbnailBitmap(src: Bitmap): Bitmap {
    val longest = maxOf(src.width, src.height)
    if (longest <= 180) return src
    val scale = 180f / longest
    return Bitmap.createScaledBitmap(
        src,
        (src.width * scale).toInt().coerceAtLeast(1),
        (src.height * scale).toInt().coerceAtLeast(1),
        true
    )
}

private fun transformBitmap(src: Bitmap, degrees: Float, flipHorizontal: Boolean): Bitmap {
    val m = Matrix()
    if (flipHorizontal) {
        m.postScale(-1f, 1f, src.width / 2f, src.height / 2f)
    }
    if (degrees != 0f) {
        m.postRotate(degrees)
    }
    return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
}

private fun cropAspectRatio(src: Bitmap, ratio: Float): Bitmap {
    val w = src.width
    val h = src.height
    val newW: Int
    val newH: Int
    if (w.toFloat() / h > ratio) {
        newH = h
        newW = (h * ratio).toInt().coerceAtLeast(1)
    } else {
        newW = w
        newH = (w / ratio).toInt().coerceAtLeast(1)
    }
    return Bitmap.createBitmap(src, ((w - newW) / 2).coerceAtLeast(0), ((h - newH) / 2).coerceAtLeast(0), newW, newH)
}

private fun renderFinalBitmap(
    context: Context,
    src: Bitmap,
    matrix: FloatArray,
    inks: List<InkStroke>,
    texts: List<TextOverlay>
): Bitmap {
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(out)
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(AndroidColorMatrix(matrix))
    }
    canvas.drawBitmap(src, 0f, 0f, paint)

    val w = src.width.toFloat()
    val h = src.height.toFloat()

    inks.forEach { ink ->
        if (ink.points.size >= 2) {
            val path = AndroidPath()
            path.moveTo(ink.points[0].x * w, ink.points[0].y * h)
            for (k in 1 until ink.points.size) {
                path.lineTo(ink.points[k].x * w, ink.points[k].y * h)
            }
            val strokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                style = AndroidPaint.Style.STROKE
                strokeWidth = ink.widthFraction * w
                color = ink.color
                strokeCap = AndroidPaint.Cap.ROUND
                strokeJoin = AndroidPaint.Join.ROUND
            }
            canvas.drawPath(path, strokePaint)
        }
    }

    texts.forEach { t ->
        val textPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = t.color
            textSize = t.sizeFraction * w
            typeface = androidTypeface(context, t.fontIndex, t.bold)
        }
        canvas.drawText(t.text, t.x * w, t.y * h - textPaint.ascent(), textPaint)
    }
    return out
}

private fun DrawScope.drawStroke(points: List<Offset>, color: Int, widthFraction: Float) {
    if (points.size < 2) return
    val path = Path()
    path.moveTo(points[0].x * size.width, points[0].y * size.height)
    for (k in 1 until points.size) {
        path.lineTo(points[k].x * size.width, points[k].y * size.height)
    }
    drawPath(
        path = path,
        color = Color(color),
        style = Stroke(
            width = widthFraction * size.width,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

@Composable
fun PhotoEditorScreen(
    media: MediaItemModel,
    onClose: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val accent = MaterialTheme.colorScheme.primary
    BackHandler(onBack = onClose)

    var originalBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var workingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var thumbBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var activeTool by remember { mutableStateOf(PhotoTool.FILTER) }
    var filterIndex by remember { mutableIntStateOf(0) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var warmth by remember { mutableFloatStateOf(0f) }

    var redGain by remember { mutableFloatStateOf(1f) }
    var greenGain by remember { mutableFloatStateOf(1f) }
    var blueGain by remember { mutableFloatStateOf(1f) }
    var gradeColor by remember { mutableIntStateOf(Color(0xFF00F5FF).toArgb()) }
    var gradeIntensity by remember { mutableFloatStateOf(0f) }

    val inks = remember { mutableStateListOf<InkStroke>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var inkColor by remember { mutableIntStateOf(Color(0xFFFF1744).toArgb()) }
    var inkWidth by remember { mutableFloatStateOf(0.012f) }

    val texts = remember { mutableStateListOf<TextOverlay>() }
    var selectedTextIdx by remember { mutableIntStateOf(-1) }
    var showAddTextDialog by remember { mutableStateOf(false) }
    var draftText by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(media.uri) {
        val decoded = withContext(Dispatchers.IO) { decodeEditableBitmap(context, media.uri) }
        originalBitmap = decoded
        workingBitmap = decoded
        thumbBitmap = withContext(Dispatchers.Default) { createThumbnailBitmap(decoded) }
    }

    val bmp = workingBitmap
    val colorMatrix = buildCombinedMatrix(
        filterIndex = filterIndex,
        brightness = brightness,
        contrast = contrast,
        saturation = saturation,
        warmth = warmth,
        redGain = redGain,
        greenGain = greenGain,
        blueGain = blueGain,
        gradeColorArgb = gradeColor,
        gradeIntensity = gradeIntensity
    )

    fun replaceWorkingBitmap(newBmp: Bitmap) {
        workingBitmap = newBmp
        thumbBitmap = createThumbnailBitmap(newBmp)
        inks.clear()
        texts.clear()
        selectedTextIdx = -1
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF09090E))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("photo_editor_close_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close editor", tint = Color.White)
            }
            Text(
                text = "Photo Editor",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            Spacer(Modifier.weight(1f))
            if (activeTool == PhotoTool.DRAW && inks.isNotEmpty()) {
                IconButton(
                    onClick = { inks.removeAt(inks.lastIndex) },
                    modifier = Modifier.testTag("photo_editor_undo_draw")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke", tint = Color.White)
                }
            }
            Button(
                onClick = {
                    bmp?.let { source ->
                        isSaving = true
                        val savedInks = inks.toList()
                        val savedTexts = texts.toList()
                        val savedMatrix = colorMatrix
                        scope.launch {
                            val saved = withContext(Dispatchers.IO) {
                                val rendered = renderFinalBitmap(context, source, savedMatrix, savedInks, savedTexts)
                                MediaRepository.saveEditedBitmap(context, rendered) != null
                            }
                            isSaving = false
                            Toast.makeText(
                                context,
                                if (saved) "Saved to Ghost Gallery album" else "Save failed",
                                Toast.LENGTH_SHORT
                            ).show()
                            if (saved) onSaved()
                        }
                    }
                },
                enabled = bmp != null && !isSaving,
                modifier = Modifier.testTag("photo_editor_save_button")
            ) {
                Text(if (isSaving) "Saving..." else "Save")
            }
        }

        if (bmp == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = accent)
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val ratio = bmp.width.toFloat() / bmp.height
                val boxW = if (maxWidth / maxHeight > ratio) maxHeight * ratio else maxWidth
                val boxH = boxW / ratio
                val wPx = with(density) { boxW.toPx() }
                val hPx = with(density) { boxH.toPx() }

                Box(modifier = Modifier.size(boxW, boxH)) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Edited photo preview",
                        contentScale = ContentScale.FillBounds,
                        colorFilter = ColorFilter.colorMatrix(ColorMatrix(colorMatrix)),
                        modifier = Modifier.fillMaxSize()
                    )

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(activeTool, inkColor, inkWidth) {
                                if (activeTool == PhotoTool.DRAW) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            currentStroke = listOf(Offset(start.x / wPx, start.y / hPx))
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            currentStroke = currentStroke + Offset(
                                                (change.position.x / wPx).coerceIn(0f, 1f),
                                                (change.position.y / hPx).coerceIn(0f, 1f)
                                            )
                                        },
                                        onDragEnd = {
                                            if (currentStroke.size > 1) {
                                                inks.add(InkStroke(currentStroke, inkColor, inkWidth))
                                            }
                                            currentStroke = emptyList()
                                        }
                                    )
                                }
                            }
                    ) {
                        inks.forEach { drawStroke(it.points, it.color, it.widthFraction) }
                        drawStroke(currentStroke, inkColor, inkWidth)
                    }

                    texts.forEachIndexed { idx, item ->
                        Text(
                            text = item.text,
                            color = Color(item.color),
                            fontFamily = composeFontFamily(item.fontIndex),
                            fontWeight = if (item.bold) FontWeight.Bold else FontWeight.Normal,
                            fontSize = with(density) { (item.sizeFraction * wPx).toSp() },
                            modifier = Modifier
                                .offset {
                                    IntOffset((item.x * wPx).toInt(), (item.y * hPx).toInt())
                                }
                                .then(
                                    if (idx == selectedTextIdx && activeTool == PhotoTool.TEXT) {
                                        Modifier
                                            .border(1.dp, accent, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    } else {
                                        Modifier
                                    }
                                )
                                .pointerInput(idx, activeTool) {
                                    if (activeTool == PhotoTool.TEXT) {
                                        detectTapGestures { selectedTextIdx = idx }
                                    }
                                }
                                .pointerInput(idx, activeTool) {
                                    if (activeTool == PhotoTool.TEXT) {
                                        detectDragGestures(
                                            onDragStart = { selectedTextIdx = idx }
                                        ) { change, drag ->
                                            change.consume()
                                            if (idx < texts.size) {
                                                texts[idx] = texts[idx].copy(
                                                    x = (texts[idx].x + drag.x / wPx).coerceIn(0f, 0.9f),
                                                    y = (texts[idx].y + drag.y / hPx).coerceIn(0f, 0.9f)
                                                )
                                            }
                                        }
                                    }
                                }
                        )
                    }
                }
            }
        }

        // Tool Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PhotoTool.entries.forEach { tool ->
                val active = activeTool == tool
                Surface(
                    onClick = { activeTool = tool },
                    shape = RoundedCornerShape(20.dp),
                    color = if (active) accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.06f),
                    border = if (active) androidx.compose.foundation.BorderStroke(1.dp, accent) else null,
                    modifier = Modifier.testTag("photo_tool_${tool.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = null,
                            tint = if (active) accent else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tool.label,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) accent else Color.White
                        )
                    }
                }
            }
        }

        // Tool Controls Panel
        Surface(
            color = Color(0xFF12121A),
            modifier = Modifier
                .fillMaxWidth()
                .height(185.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                when (activeTool) {
                    PhotoTool.FILTER -> {
                        val thumb = thumbBitmap
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PhotoFilters.forEachIndexed { idx, f ->
                                val selected = filterIndex == idx
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable { filterIndex = idx }
                                ) {
                                    if (thumb != null) {
                                        Image(
                                            bitmap = thumb.asImageBitmap(),
                                            contentDescription = f.name,
                                            contentScale = ContentScale.Crop,
                                            colorFilter = ColorFilter.colorMatrix(ColorMatrix(f.matrix)),
                                            modifier = Modifier
                                                .size(84.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) accent else Color.White.copy(alpha = 0.15f),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = f.name,
                                        fontSize = 12.sp,
                                        color = if (selected) accent else Color.White
                                    )
                                }
                            }
                        }
                    }

                    PhotoTool.ADJUST -> {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            LabeledSlider("Brightness", brightness, -0.8f..0.8f) { brightness = it }
                            LabeledSlider("Contrast", contrast, 0.5f..1.6f) { contrast = it }
                            LabeledSlider("Saturation", saturation, 0f..2f) { saturation = it }
                            LabeledSlider("Warmth", warmth, -1f..1f) { warmth = it }
                            TextButton(
                                onClick = {
                                    brightness = 0f
                                    contrast = 1f
                                    saturation = 1f
                                    warmth = 0f
                                },
                                modifier = Modifier.testTag("photo_adjust_reset")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset adjustments")
                            }
                        }
                    }

                    PhotoTool.GRADING -> {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            Text(
                                text = "Color Grade Tint",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(6.dp))
                            ColorSwatchRow(
                                selectedColorArgb = gradeColor,
                                colors = GhostPalettes.EditorColors,
                                pickerTitle = "Pick Grading Tint Color",
                                onPick = { picked ->
                                    gradeColor = picked.toArgb()
                                    if (gradeIntensity == 0f) gradeIntensity = 0.22f
                                }
                            )
                            Spacer(Modifier.height(4.dp))
                            LabeledSlider("Tint Mix", gradeIntensity, 0f..0.65f) { gradeIntensity = it }
                            LabeledSlider("Red", redGain, 0.5f..1.5f) { redGain = it }
                            LabeledSlider("Green", greenGain, 0.5f..1.5f) { greenGain = it }
                            LabeledSlider("Blue", blueGain, 0.5f..1.5f) { blueGain = it }
                            TextButton(
                                onClick = {
                                    redGain = 1f
                                    greenGain = 1f
                                    blueGain = 1f
                                    gradeIntensity = 0f
                                },
                                modifier = Modifier.testTag("photo_grading_reset")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset color grading")
                            }
                        }
                    }

                    PhotoTool.DRAW -> {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Draw with your finger",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.weight(1f)
                                )
                                if (inks.isNotEmpty()) {
                                    TextButton(onClick = { inks.clear() }) {
                                        Text("Clear all")
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            ColorSwatchRow(
                                selectedColorArgb = inkColor,
                                colors = GhostPalettes.EditorColors,
                                pickerTitle = "Pick Brush Color",
                                onPick = { inkColor = it.toArgb() }
                            )
                            Spacer(Modifier.height(4.dp))
                            LabeledSlider("Brush", inkWidth, 0.004f..0.045f) { inkWidth = it }
                        }
                    }

                    PhotoTool.TEXT -> {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { draftText = ""; showAddTextDialog = true },
                                    modifier = Modifier.testTag("photo_add_text_button")
                                ) {
                                    Text("+ Add Text")
                                }
                                if (selectedTextIdx in texts.indices) {
                                    TextButton(
                                        onClick = {
                                            texts.removeAt(selectedTextIdx)
                                            selectedTextIdx = -1
                                        },
                                        modifier = Modifier.testTag("photo_delete_text_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }

                            if (selectedTextIdx in texts.indices) {
                                val selected = texts[selectedTextIdx]
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    EditorFontNames.forEachIndexed { fIdx, fontName ->
                                        OutlinedButton(
                                            onClick = {
                                                texts[selectedTextIdx] = selected.copy(fontIndex = fIdx)
                                            }
                                        ) {
                                            Text(
                                                text = fontName,
                                                color = if (selected.fontIndex == fIdx) accent else Color.White
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            texts[selectedTextIdx] = selected.copy(bold = !selected.bold)
                                        }
                                    ) {
                                        Text(
                                            text = "Bold",
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected.bold) accent else Color.White
                                        )
                                    }
                                }
                                ColorSwatchRow(
                                    selectedColorArgb = selected.color,
                                    colors = GhostPalettes.EditorColors,
                                    onPick = { c ->
                                        texts[selectedTextIdx] = selected.copy(color = c.toArgb())
                                    }
                                )
                                LabeledSlider("Size", selected.sizeFraction, 0.03f..0.22f) { v ->
                                    texts[selectedTextIdx] = selected.copy(sizeFraction = v)
                                }
                            } else {
                                Text(
                                    text = "Tap a text layer on the photo to customize, or drag it to move.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }

                    PhotoTool.CROP -> {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "1:1" to 1f,
                                    "4:5" to 0.8f,
                                    "16:9" to 16f / 9f,
                                    "9:16" to 9f / 16f
                                ).forEach { (label, ratio) ->
                                    OutlinedButton(
                                        onClick = { bmp?.let { replaceWorkingBitmap(cropAspectRatio(it, ratio)) } }
                                    ) {
                                        Text(label)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { bmp?.let { replaceWorkingBitmap(transformBitmap(it, -90f, false)) } }
                                ) {
                                    Icon(Icons.Rounded.RotateLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("90°")
                                }
                                OutlinedButton(
                                    onClick = { bmp?.let { replaceWorkingBitmap(transformBitmap(it, 90f, false)) } }
                                ) {
                                    Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("90°")
                                }
                                OutlinedButton(
                                    onClick = { bmp?.let { replaceWorkingBitmap(transformBitmap(it, 0f, true)) } }
                                ) {
                                    Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Flip")
                                }
                                TextButton(
                                    onClick = { originalBitmap?.let { replaceWorkingBitmap(it) } }
                                ) {
                                    Text("Reset")
                                }
                            }
                            Text(
                                text = "Note: crop/rotate resets drawn strokes and text layers.",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.55f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddTextDialog) {
        AlertDialog(
            onDismissRequest = { showAddTextDialog = false },
            containerColor = Color(0xFF171722),
            title = { Text("Add Text Overlay", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    singleLine = true,
                    label = { Text("Your text") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (draftText.isNotBlank()) {
                            texts.add(
                                TextOverlay(
                                    text = draftText.trim(),
                                    x = 0.25f,
                                    y = 0.42f,
                                    sizeFraction = 0.085f,
                                    color = Color.White.toArgb(),
                                    bold = true,
                                    fontIndex = 1
                                )
                            )
                            selectedTextIdx = texts.lastIndex
                        }
                        showAddTextDialog = false
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTextDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            modifier = Modifier.width(86.dp),
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.85f)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(1f)
        )
    }
}
