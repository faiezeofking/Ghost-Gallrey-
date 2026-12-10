package com.ghost.gallery.ui.screens

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.RgbFilter
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.ghost.gallery.data.MediaItemModel
import com.ghost.gallery.data.MediaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private fun readVideoDurationMs(context: Context, uri: Uri): Long {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 1000L
    } catch (_: Exception) {
        1000L
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
}

private fun exportEditedVideo(
    context: Context,
    uri: Uri,
    startMs: Long,
    endMs: Long,
    lookIndex: Int,
    muteAudio: Boolean,
    onDone: (File?) -> Unit
) {
    val outputFile = File(context.cacheDir, "gg_video_${System.currentTimeMillis()}.mp4")
    val clipConfig = MediaItem.ClippingConfiguration.Builder()
        .setStartPositionMs(startMs.coerceAtLeast(0L))
        .setEndPositionMs(endMs.coerceAtLeast(startMs + 200L))
        .build()

    val mediaItem = MediaItem.Builder()
        .setUri(uri)
        .setClippingConfiguration(clipConfig)
        .build()

    val videoEffects: List<Effect> = when (lookIndex) {
        1 -> listOf(RgbFilter.createGrayscaleFilter())
        2 -> listOf(Brightness(0.15f))
        3 -> listOf(Contrast(0.4f))
        4 -> listOf(HslAdjustment.Builder().adjustSaturation(50f).build())
        else -> emptyList()
    }

    val editedItem = EditedMediaItem.Builder(mediaItem)
        .setRemoveAudio(muteAudio)
        .setEffects(Effects(emptyList(), videoEffects))
        .build()

    val transformer = Transformer.Builder(context)
        .addListener(object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                onDone(outputFile)
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                outputFile.delete()
                onDone(null)
            }
        })
        .build()

    transformer.start(editedItem, outputFile.absolutePath)
}

@Composable
fun VideoEditorScreen(
    media: MediaItemModel,
    onClose: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    BackHandler(enabled = true) {
        if (!isExportingStatePlaceholder()) Unit
        onClose()
    }

    var durationMs by remember { mutableLongStateOf(1000L) }
    var startRatio by remember { mutableFloatStateOf(0f) }
    var endRatio by remember { mutableFloatStateOf(1f) }
    var lookIndex by remember { mutableIntStateOf(0) }
    var muteAudio by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    LaunchedEffect(media.uri) {
        durationMs = withContext(Dispatchers.IO) { readVideoDurationMs(context, media.uri) }
    }

    val startMs = (startRatio * durationMs).toLong()
    val endMs = (endRatio * durationMs).toLong()
    val looks = listOf("Original", "B&W", "Bright", "Contrast", "Vivid")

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
                onClick = { if (!isExporting) onClose() },
                modifier = Modifier.testTag("video_editor_close_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close video editor", tint = Color.White)
            }
            Text(
                text = "Video Editor (Phase 1)",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    isExporting = true
                    exportEditedVideo(
                        context = context,
                        uri = media.uri,
                        startMs = startMs,
                        endMs = endMs,
                        lookIndex = lookIndex,
                        muteAudio = muteAudio
                    ) { exportedFile ->
                        scope.launch {
                            val ok = exportedFile != null && withContext(Dispatchers.IO) {
                                val saved = MediaRepository.saveEditedVideo(context, exportedFile) != null
                                exportedFile.delete()
                                saved
                            }
                            isExporting = false
                            Toast.makeText(
                                context,
                                if (ok) "Exported to Ghost Gallery album" else "Video export failed",
                                Toast.LENGTH_SHORT
                            ).show()
                            if (ok) onSaved()
                        }
                    }
                },
                enabled = !isExporting,
                modifier = Modifier.testTag("video_editor_export_button")
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        color = Color.Black,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Exporting...")
                } else {
                    Text("Export")
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black)
        ) {
            InAppVideoPlayer(uri = media.uri, isActivePage = true, autoPlay = false)
        }

        Surface(
            color = Color(0xFF12121A),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCut,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Trim: ${MediaRepository.formatDuration(startMs)} – ${MediaRepository.formatDuration(endMs)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }

                Slider(
                    value = startRatio,
                    onValueChange = { startRatio = it.coerceAtMost((endRatio - 0.03f).coerceAtLeast(0f)) },
                    valueRange = 0f..1f
                )
                Slider(
                    value = endRatio,
                    onValueChange = { endRatio = it.coerceAtLeast((startRatio + 0.03f).coerceAtMost(1f)) },
                    valueRange = 0f..1f
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.MovieFilter,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Look (applied on export)",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    looks.forEachIndexed { idx, name ->
                        val active = lookIndex == idx
                        OutlinedButton(
                            onClick = { lookIndex = idx },
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (active) accent else Color.White.copy(alpha = 0.25f)
                            )
                        ) {
                            Text(
                                text = name,
                                color = if (active) accent else Color.White,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Mute audio",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = muteAudio,
                        onCheckedChange = { muteAudio = it },
                        modifier = Modifier.testTag("video_editor_mute_switch")
                    )
                }

                Surface(
                    color = Color.White.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Phase 2 roadmap: text & stickers on video, speed control, effects, transitions, background cutout, and music.",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

private fun isExportingStatePlaceholder(): Boolean = false
