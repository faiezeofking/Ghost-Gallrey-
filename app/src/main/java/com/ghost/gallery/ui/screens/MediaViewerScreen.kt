@file:OptIn(ExperimentalFoundationApi::class)

package com.ghost.gallery.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.ImageLoader
import coil.compose.AsyncImage
import com.ghost.gallery.data.GalleryScreen
import com.ghost.gallery.data.MediaItemModel
import com.ghost.gallery.data.MediaRepository

@Composable
fun InAppVideoPlayer(
    uri: Uri,
    isActivePage: Boolean = true,
    autoPlay: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val exoPlayer = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = autoPlay
        }
    }

    LaunchedEffect(isActivePage) {
        if (!isActivePage) {
            exoPlayer.pause()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = true
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun ZoomablePhoto(
    uri: Uri,
    name: String,
    imageLoader: ImageLoader,
    onSingleTap: () -> Unit
) {
    var scale by remember(uri) { mutableFloatStateOf(1f) }
    var offset by remember(uri) { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(uri) {
                detectTapGestures(
                    onTap = { onSingleTap() },
                    onDoubleTap = {
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            }
            .pointerInput(uri) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        if (pointerCount >= 2 || scale > 1.02f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                            scale = newScale
                            if (newScale > 1.02f) {
                                val maxOffset = (newScale - 1f) * 500f
                                offset = Offset(
                                    x = (offset.x + panChange.x).coerceIn(-maxOffset, maxOffset),
                                    y = (offset.y + panChange.y).coerceIn(-maxOffset, maxOffset)
                                )
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else {
                                offset = Offset.Zero
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = uri,
            contentDescription = name,
            imageLoader = imageLoader,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )
    }
}

@Composable
fun MediaViewerScreen(
    items: List<MediaItemModel>,
    initialIndex: Int,
    imageLoader: ImageLoader,
    sourceScreen: GalleryScreen,
    onClose: () -> Unit,
    onDelete: (MediaItemModel) -> Unit,
    onHide: (MediaItemModel) -> Unit,
    onUnhide: (MediaItemModel) -> Unit,
    onRestore: (MediaItemModel) -> Unit,
    onCopyToAlbum: (MediaItemModel) -> Unit,
    onMoveToAlbum: (MediaItemModel) -> Unit,
    onEdit: (MediaItemModel) -> Unit
) {
    if (items.isEmpty()) {
        onClose()
        return
    }
    val context = LocalContext.current
    BackHandler(onBack = onClose)

    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, items.lastIndex),
        pageCount = { items.size }
    )
    var showChrome by remember { mutableStateOf(true) }
    var showMoreMenu by remember { mutableStateOf(false) }

    val currentItem = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            key = { index -> items[index].uri.toString() }
        ) { pageIndex ->
            val media = items[pageIndex]
            if (media.isVideo) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(top = 56.dp, bottom = 76.dp)
                ) {
                    InAppVideoPlayer(
                        uri = media.uri,
                        isActivePage = pagerState.currentPage == pageIndex,
                        autoPlay = false
                    )
                }
            } else {
                ZoomablePhoto(
                    uri = media.uri,
                    name = media.name,
                    imageLoader = imageLoader,
                    onSingleTap = { showChrome = !showChrome }
                )
            }
        }

        if (showChrome || currentItem.isVideo) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("viewer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Close viewer",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentItem.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = listOfNotNull(
                            MediaRepository.formatDate(currentItem.dateAddedSec).takeIf { it.isNotEmpty() },
                            MediaRepository.formatSize(currentItem.sizeBytes).takeIf { it.isNotEmpty() }
                        ).joinToString(" • ")
                        if (subtitle.isNotEmpty()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.7f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ViewerActionButton(
                        icon = Icons.Rounded.Share,
                        label = "Share",
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = if (currentItem.isVideo) "video/*" else "image/*"
                                putExtra(Intent.EXTRA_STREAM, currentItem.uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share"))
                        },
                        modifier = Modifier.testTag("viewer_share_button")
                    )

                    if (sourceScreen == GalleryScreen.MAIN) {
                        ViewerActionButton(
                            icon = Icons.Rounded.Edit,
                            label = "Edit",
                            onClick = { onEdit(currentItem) },
                            modifier = Modifier.testTag("viewer_edit_button")
                        )
                    }

                    if (sourceScreen == GalleryScreen.HIDDEN) {
                        ViewerActionButton(
                            icon = Icons.Rounded.Visibility,
                            label = "Unhide",
                            onClick = { onUnhide(currentItem) },
                            modifier = Modifier.testTag("viewer_unhide_button")
                        )
                    }

                    if (sourceScreen == GalleryScreen.RECENT) {
                        ViewerActionButton(
                            icon = Icons.Rounded.RestoreFromTrash,
                            label = "Restore",
                            onClick = { onRestore(currentItem) },
                            modifier = Modifier.testTag("viewer_restore_button")
                        )
                    }

                    ViewerActionButton(
                        icon = Icons.Rounded.Delete,
                        label = if (sourceScreen == GalleryScreen.RECENT) "Forever" else "Delete",
                        onClick = { onDelete(currentItem) },
                        modifier = Modifier.testTag("viewer_delete_button")
                    )

                    if (sourceScreen == GalleryScreen.MAIN) {
                        Box {
                            ViewerActionButton(
                                icon = Icons.Rounded.MoreVert,
                                label = "More",
                                onClick = { showMoreMenu = true },
                                modifier = Modifier.testTag("viewer_more_button")
                            )
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false }
                            ) {
                                if (!currentItem.isVideo) {
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Wallpaper, contentDescription = null)
                                        },
                                        text = { Text("Set as wallpaper") },
                                        onClick = {
                                            showMoreMenu = false
                                            val wpIntent = Intent(Intent.ACTION_ATTACH_DATA).apply {
                                                setDataAndType(currentItem.uri, "image/*")
                                                putExtra("mimeType", "image/*")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            try {
                                                context.startActivity(
                                                    Intent.createChooser(wpIntent, "Set as wallpaper")
                                                )
                                            } catch (_: Exception) {
                                                Toast.makeText(
                                                    context,
                                                    "No wallpaper handler found",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                                    },
                                    text = { Text("Copy to album") },
                                    onClick = {
                                        showMoreMenu = false
                                        onCopyToAlbum(currentItem)
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.Rounded.DriveFileMove, contentDescription = null)
                                    },
                                    text = { Text("Move to album") },
                                    onClick = {
                                        showMoreMenu = false
                                        onMoveToAlbum(currentItem)
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null)
                                    },
                                    text = { Text("Hide") },
                                    onClick = {
                                        showMoreMenu = false
                                        onHide(currentItem)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewerActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}
