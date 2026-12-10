package com.ghost.gallery.ui.components

import android.graphics.Color as AndroidColor
import android.os.Build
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ghost.gallery.R
import com.ghost.gallery.data.MediaRepository
import com.ghost.gallery.data.PrefsStore
import com.ghost.gallery.ui.theme.GhostPalettes
import com.ghost.gallery.ui.theme.JetBrainsMonoFamily
import java.util.Locale

fun buildCustomGradientBrush(start: Color, end: Color, direction: Int): Brush {
    val stops = listOf(
        start.copy(alpha = 0.88f),
        end.copy(alpha = 0.72f)
    )
    return when (direction) {
        1 -> Brush.horizontalGradient(stops)
        2 -> Brush.linearGradient(
            colors = stops,
            start = Offset.Zero,
            end = Offset(1200f, 1800f)
        )
        else -> Brush.verticalGradient(stops + Color(0xFF07070B))
    }
}

@Composable
fun GhostBackground(prefs: PrefsStore) {
    val context = LocalContext.current
    val wallpaperFile = remember(prefs.wallpaperStamp) { MediaRepository.wallpaperFile(context) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06060A))
    ) {
        if (prefs.hasCustomWallpaper && wallpaperFile.exists()) {
            val blurModifier = if (prefs.blurWallpaper && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(26.dp, BlurredEdgeTreatment.Unbounded)
            } else {
                Modifier
            }
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(wallpaperFile)
                    .memoryCacheKey("wp_${prefs.wallpaperStamp}")
                    .diskCacheKey("wp_${prefs.wallpaperStamp}")
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
            )
        } else {
            val brush = when {
                prefs.useCustomGradient -> buildCustomGradientBrush(
                    start = Color(prefs.gradientStart),
                    end = Color(prefs.gradientEnd),
                    direction = prefs.gradientDirection
                )
                prefs.presetIndex in GhostPalettes.WallpaperPresets.indices -> {
                    val preset = GhostPalettes.WallpaperPresets[prefs.presetIndex]
                    Brush.verticalGradient(listOf(preset.start, preset.end, Color(0xFF07070B)))
                }
                else -> Brush.verticalGradient(
                    listOf(Color(prefs.bgColor).copy(alpha = 0.55f), Color(0xFF07070B))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(brush)
            )
        }
    }
}

@Composable
fun ColorSwatchRow(
    selectedColorArgb: Int,
    colors: List<Color>,
    onPick: (Color) -> Unit,
    modifier: Modifier = Modifier,
    showCustomPicker: Boolean = true,
    pickerTitle: String = "Select Color"
) {
    var openPicker by remember { mutableStateOf(false) }
    val selectedColor = Color(selectedColorArgb)

    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showCustomPicker) {
            val rainbow = Brush.sweepGradient(
                listOf(
                    Color(0xFFFF0000),
                    Color(0xFFFFFF00),
                    Color(0xFF00FF00),
                    Color(0xFF00FFFF),
                    Color(0xFF0000FF),
                    Color(0xFFFF00FF),
                    Color(0xFFFF0000)
                )
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(rainbow)
                    .border(2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .clickable { openPicker = true }
                    .testTag("open_color_box_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(selectedColor)
                        .border(1.dp, Color.White, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Colorize,
                        contentDescription = "Open color select box",
                        tint = if (selectedColor.luminance() > 0.55f) Color.Black else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        colors.forEach { color ->
            val selected = selectedColorArgb == color.toArgb()
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                        shape = CircleShape
                    )
                    .clickable { onPick(color) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    val iconTint = if (color.luminance() > 0.55f) Color.Black else Color.White
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected color",
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (openPicker) {
        ColorPickerBoxDialog(
            title = pickerTitle,
            initialColor = selectedColor,
            onDismiss = { openPicker = false },
            onConfirm = { picked ->
                openPicker = false
                onPick(picked)
            }
        )
    }
}

@Composable
fun ColorPickerBoxDialog(
    title: String,
    initialColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit
) {
    val initialHsv = remember(initialColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialColor.toArgb(), it) }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }

    val currentColor = remember(hue, sat, value) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
    }
    val pureHueColor = remember(hue) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
    }
    val hexLabel = remember(currentColor) {
        String.format(Locale.US, "#%06X", 0xFFFFFF and currentColor.toArgb())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF171722),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = Color.White, modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(currentColor)
                        .border(1.5.dp, Color.White, RoundedCornerShape(8.dp))
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 2D Saturation / Value Color Select Box
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                sat = (pos.x / size.width).coerceIn(0f, 1f)
                                value = 1f - (pos.y / size.height).coerceIn(0f, 1f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                sat = (change.position.x / size.width).coerceIn(0f, 1f)
                                value = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                            }
                        }
                ) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.White, pureHueColor)
                        )
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black)
                        )
                    )
                    val cx = sat * size.width
                    val cy = (1f - value) * size.height
                    drawCircle(
                        color = Color.White,
                        radius = 11.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.65f),
                        radius = 8.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                // Hue Rainbow Bar
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                hue = ((pos.x / size.width).coerceIn(0f, 1f)) * 360f
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                hue = ((change.position.x / size.width).coerceIn(0f, 1f)) * 360f
                            }
                        }
                ) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFFF0000),
                                Color(0xFFFFFF00),
                                Color(0xFF00FF00),
                                Color(0xFF00FFFF),
                                Color(0xFF0000FF),
                                Color(0xFFFF00FF),
                                Color(0xFFFF0000)
                            )
                        )
                    )
                    val hx = (hue / 360f) * size.width
                    drawCircle(
                        color = Color.White,
                        radius = 11.dp.toPx(),
                        center = Offset(hx, size.height / 2f),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }

                // Live Preview & Hex
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(currentColor)
                            .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = hexLabel,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (currentColor.luminance() > 0.55f) Color.Black else Color.White
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(currentColor) },
                modifier = Modifier.testTag("color_box_apply_button")
            ) {
                Text("Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun PinLockScreen(
    title: String,
    subtitle: String,
    expectedPin: String,
    onSuccess: () -> Unit,
    onCancel: (() -> Unit)?
) {
    var input by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onBackground

    fun appendDigit(digit: String) {
        if (input.length >= 4) return
        val next = input + digit
        input = next
        isError = false
        if (next.length == 4) {
            if (next == expectedPin) {
                onSuccess()
            } else {
                input = ""
                isError = true
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(2.dp, accent, CircleShape)
                    .background(Color(0xFF0F0F16)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = "Ghost Gallery logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = textColor
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isError) "Incorrect PIN. Try again." else subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isError) MaterialTheme.colorScheme.error else textColor.copy(alpha = 0.7f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(4) { index ->
                    val filled = index < input.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (filled) accent else Color.Transparent)
                            .border(
                                width = 2.dp,
                                color = if (isError) MaterialTheme.colorScheme.error else if (filled) accent else textColor.copy(alpha = 0.45f),
                                shape = CircleShape
                            )
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        row.forEach { digit ->
                            PinKeyButton(
                                label = digit,
                                textColor = textColor,
                                onClick = { appendDigit(digit) },
                                modifier = Modifier.testTag("pin_key_$digit")
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Surface(
                        onClick = { input = ""; isError = false },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("pin_clear_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "CLR",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textColor.copy(alpha = 0.8f)
                            )
                        }
                    }

                    PinKeyButton(
                        label = "0",
                        textColor = textColor,
                        onClick = { appendDigit("0") },
                        modifier = Modifier.testTag("pin_key_0")
                    )

                    Surface(
                        onClick = { if (input.isNotEmpty()) input = input.dropLast(1) },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("pin_backspace_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Backspace",
                                tint = textColor
                            )
                        }
                    }
                }
            }

            if (onCancel != null) {
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("pin_cancel_button")
                ) {
                    Text("Cancel", color = textColor.copy(alpha = 0.8f))
                }
            }
        }
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.12f),
        modifier = modifier.size(68.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor
            )
        }
    }
}

@Composable
fun PinSetupDialog(
    title: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF171722),
        title = { Text(title, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Enter a 4-digit numeric PIN.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f)
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { next ->
                        if (next.length <= 4 && next.all { it.isDigit() }) {
                            pinInput = next
                        }
                    },
                    singleLine = true,
                    label = { Text("4-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_setup_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (pinInput.length == 4) onSave(pinInput) },
                enabled = pinInput.length == 4,
                modifier = Modifier.testTag("pin_setup_save_button")
            ) {
                Text("Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
