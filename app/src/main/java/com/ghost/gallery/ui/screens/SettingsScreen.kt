package com.ghost.gallery.ui.screens

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ghost.gallery.data.MediaRepository
import com.ghost.gallery.data.PrefsStore
import com.ghost.gallery.ui.components.ColorSwatchRow
import com.ghost.gallery.ui.components.PinSetupDialog
import com.ghost.gallery.ui.components.buildCustomGradientBrush
import com.ghost.gallery.ui.theme.GhostPalettes

private enum class PinDialogTarget {
    APP_LOCK_ENABLE,
    APP_PIN_CHANGE,
    HIDDEN_LOCK_ENABLE,
    HIDDEN_PIN_CHANGE
}

@Composable
fun SettingsScreen(
    prefs: PrefsStore,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    var pinTarget by remember { mutableStateOf<PinDialogTarget?>(null) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = MediaRepository.saveWallpaperFromUri(context, uri)
            if (saved) {
                prefs.update {
                    hasCustomWallpaper = true
                    presetIndex = -1
                    useCustomGradient = false
                    wallpaperStamp = System.currentTimeMillis()
                }
            } else {
                Toast.makeText(context, "Could not load selected image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val textColor = MaterialTheme.colorScheme.onBackground

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = textColor
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = textColor
                )
            }

            SettingsCard(
                title = "Neon Background Colors",
                icon = Icons.Rounded.Palette
            ) {
                ColorSwatchRow(
                    selectedColorArgb = if (!prefs.hasCustomWallpaper && prefs.presetIndex == -1 && !prefs.useCustomGradient) {
                        prefs.bgColor
                    } else {
                        0
                    },
                    colors = GhostPalettes.NeonBackgrounds,
                    pickerTitle = "Pick Background Color",
                    onPick = { color ->
                        prefs.update {
                            bgColor = color.toArgb()
                            presetIndex = -1
                            hasCustomWallpaper = false
                            useCustomGradient = false
                        }
                    }
                )
            }

            SettingsCard(
                title = "App Text Color",
                icon = Icons.Rounded.TextFields
            ) {
                Text(
                    text = "Pick any color for app headings, labels, and icons using swatches or the color box.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor.copy(alpha = 0.72f)
                )
                Spacer(Modifier.height(10.dp))
                ColorSwatchRow(
                    selectedColorArgb = prefs.textColor,
                    colors = GhostPalettes.EditorColors,
                    pickerTitle = "Pick App Text Color",
                    onPick = { color ->
                        prefs.update { this.textColor = color.toArgb() }
                    }
                )
                if (prefs.textColor != Color.White.toArgb()) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = { prefs.update { this.textColor = Color.White.toArgb() } },
                        modifier = Modifier.testTag("reset_text_color_button")
                    ) {
                        Text("Reset to White")
                    }
                }
            }

            SettingsCard(
                title = "Wallpapers & Blur",
                icon = Icons.Rounded.Wallpaper
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GhostPalettes.WallpaperPresets.forEachIndexed { index, preset ->
                        val active = prefs.presetIndex == index && !prefs.hasCustomWallpaper && !prefs.useCustomGradient
                        Box(
                            modifier = Modifier
                                .size(width = 74.dp, height = 110.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(listOf(preset.start, preset.end)))
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    prefs.update {
                                        presetIndex = index
                                        hasCustomWallpaper = false
                                        useCustomGradient = false
                                    }
                                },
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Text(
                                text = preset.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .padding(vertical = 4.dp, horizontal = 6.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            wallpaperPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("choose_wallpaper_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Choose Photo")
                    }
                    if (prefs.hasCustomWallpaper) {
                        OutlinedButton(
                            onClick = {
                                prefs.update {
                                    hasCustomWallpaper = false
                                    presetIndex = 0
                                    useCustomGradient = false
                                }
                            },
                            modifier = Modifier.testTag("remove_wallpaper_button")
                        ) {
                            Text("Remove")
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BlurOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Blur wallpaper",
                            style = MaterialTheme.typography.bodyLarge,
                            color = textColor
                        )
                        Text(
                            text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                "Softens custom photo background"
                            } else {
                                "Requires Android 12 or newer"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor.copy(alpha = 0.65f)
                        )
                    }
                    Switch(
                        checked = prefs.blurWallpaper,
                        onCheckedChange = { enabled ->
                            prefs.update { blurWallpaper = enabled }
                        },
                        modifier = Modifier.testTag("blur_wallpaper_switch")
                    )
                }
            }

            SettingsCard(
                title = "App Theme Accent Color",
                icon = Icons.Rounded.Palette
            ) {
                Text(
                    text = "Applies to buttons, tabs, selection highlights, and logo ring.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor.copy(alpha = 0.7f)
                )
                Spacer(Modifier.height(10.dp))
                ColorSwatchRow(
                    selectedColorArgb = prefs.accentColor,
                    colors = GhostPalettes.EditorColors,
                    pickerTitle = "Pick Accent Color",
                    onPick = { color ->
                        prefs.update { accentColor = color.toArgb() }
                    }
                )
            }

            SettingsCard(
                title = "Custom Gradient Background",
                icon = Icons.Rounded.Gradient
            ) {
                Text(
                    text = "Start color",
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor.copy(alpha = 0.85f)
                )
                Spacer(Modifier.height(6.dp))
                ColorSwatchRow(
                    selectedColorArgb = prefs.gradientStart,
                    colors = GhostPalettes.EditorColors,
                    pickerTitle = "Pick Gradient Start Color",
                    onPick = { color ->
                        prefs.update {
                            gradientStart = color.toArgb()
                            useCustomGradient = true
                            hasCustomWallpaper = false
                            presetIndex = -1
                        }
                    }
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "End color",
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor.copy(alpha = 0.85f)
                )
                Spacer(Modifier.height(6.dp))
                ColorSwatchRow(
                    selectedColorArgb = prefs.gradientEnd,
                    colors = GhostPalettes.EditorColors,
                    pickerTitle = "Pick Gradient End Color",
                    onPick = { color ->
                        prefs.update {
                            gradientEnd = color.toArgb()
                            useCustomGradient = true
                            hasCustomWallpaper = false
                            presetIndex = -1
                        }
                    }
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Gradient direction",
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor.copy(alpha = 0.85f)
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Vertical", "Horizontal", "Diagonal").forEachIndexed { dirIdx, label ->
                        val active = prefs.gradientDirection == dirIdx
                        OutlinedButton(
                            onClick = {
                                prefs.update {
                                    gradientDirection = dirIdx
                                    useCustomGradient = true
                                    hasCustomWallpaper = false
                                    presetIndex = -1
                                }
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f)
                            )
                        ) {
                            Text(
                                text = label,
                                color = if (active) MaterialTheme.colorScheme.primary else textColor
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            buildCustomGradientBrush(
                                start = Color(prefs.gradientStart),
                                end = Color(prefs.gradientEnd),
                                direction = prefs.gradientDirection
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                        .clickable {
                            prefs.update {
                                useCustomGradient = true
                                hasCustomWallpaper = false
                                presetIndex = -1
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (prefs.useCustomGradient) "Live Gradient Active" else "Tap to Apply Custom Gradient",
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            SettingsCard(
                title = "Security & Privacy Locks",
                icon = Icons.Rounded.Security
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lock Ghost Gallery (App)",
                            style = MaterialTheme.typography.bodyLarge,
                            color = textColor
                        )
                        Text(
                            text = "Require PIN when opening the app",
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor.copy(alpha = 0.65f)
                        )
                    }
                    Switch(
                        checked = prefs.lockApp,
                        onCheckedChange = { enabled ->
                            if (enabled && prefs.appPin.isEmpty()) {
                                pinTarget = PinDialogTarget.APP_LOCK_ENABLE
                            } else {
                                prefs.update { lockApp = enabled }
                            }
                        },
                        modifier = Modifier.testTag("lock_app_switch")
                    )
                }

                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { pinTarget = PinDialogTarget.APP_PIN_CHANGE },
                    modifier = Modifier.testTag("change_app_pin_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (prefs.appPin.isEmpty()) "Set App PIN" else "Change App PIN")
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 14.dp),
                    color = Color.White.copy(alpha = 0.12f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lock Hidden Gallery",
                            style = MaterialTheme.typography.bodyLarge,
                            color = textColor
                        )
                        Text(
                            text = "Double-tap top-left logo to open vault",
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor.copy(alpha = 0.65f)
                        )
                    }
                    Switch(
                        checked = prefs.lockHidden,
                        onCheckedChange = { enabled ->
                            if (enabled && prefs.hiddenPin.isEmpty()) {
                                pinTarget = PinDialogTarget.HIDDEN_LOCK_ENABLE
                            } else {
                                prefs.update { lockHidden = enabled }
                            }
                        },
                        modifier = Modifier.testTag("lock_hidden_switch")
                    )
                }

                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { pinTarget = PinDialogTarget.HIDDEN_PIN_CHANGE },
                    modifier = Modifier.testTag("change_hidden_pin_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (prefs.hiddenPin.isEmpty()) "Set Hidden Gallery PIN" else "Change Hidden Gallery PIN")
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    pinTarget?.let { target ->
        val title = when (target) {
            PinDialogTarget.APP_LOCK_ENABLE, PinDialogTarget.APP_PIN_CHANGE -> "Set App Lock PIN"
            PinDialogTarget.HIDDEN_LOCK_ENABLE, PinDialogTarget.HIDDEN_PIN_CHANGE -> "Set Hidden Gallery PIN"
        }
        PinSetupDialog(
            title = title,
            onDismiss = { pinTarget = null },
            onSave = { newPin ->
                prefs.update {
                    when (target) {
                        PinDialogTarget.APP_LOCK_ENABLE -> {
                            appPin = newPin
                            lockApp = true
                        }
                        PinDialogTarget.APP_PIN_CHANGE -> {
                            appPin = newPin
                        }
                        PinDialogTarget.HIDDEN_LOCK_ENABLE -> {
                            hiddenPin = newPin
                            lockHidden = true
                        }
                        PinDialogTarget.HIDDEN_PIN_CHANGE -> {
                            hiddenPin = newPin
                        }
                    }
                }
                pinTarget = null
                Toast.makeText(context, "PIN saved", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF13131D).copy(alpha = 0.85f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
