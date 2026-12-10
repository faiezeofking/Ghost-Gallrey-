@file:OptIn(ExperimentalFoundationApi::class)

package com.ghost.gallery.ui.screens

import android.Manifest
import android.app.Activity
import android.content.IntentSender
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import com.ghost.gallery.R
import com.ghost.gallery.data.AlbumGroup
import com.ghost.gallery.data.GalleryScreen
import com.ghost.gallery.data.GalleryTab
import com.ghost.gallery.data.MediaItemModel
import com.ghost.gallery.data.MediaRepository
import com.ghost.gallery.data.PrefsStore
import com.ghost.gallery.ui.components.GhostBackground
import com.ghost.gallery.ui.components.PinLockScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun GhostGalleryRoot(
    prefs: PrefsStore,
    appUnlocked: Boolean,
    onUnlockApp: () -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember {
        ImageLoader.Builder(context)
            .components { add(VideoFrameDecoder.Factory()) }
            .build()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GhostBackground(prefs)
        if (prefs.lockApp && prefs.appPin.isNotEmpty() && !appUnlocked) {
            PinLockScreen(
                title = stringResource(R.string.app_name),
                subtitle = "Enter App PIN to continue",
                expectedPin = prefs.appPin,
                onSuccess = onUnlockApp,
                onCancel = null
            )
        } else {
            GalleryWorkspace(prefs = prefs, imageLoader = imageLoader)
        }
    }
}

@Composable
private fun GalleryWorkspace(
    prefs: PrefsStore,
    imageLoader: ImageLoader
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary

    val permissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    fun hasMediaPermission(): Boolean {
        val fullGranted = permissions.all {
            context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
        }
        val partialGranted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            context.checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
        return fullGranted || partialGranted
    }

    var permissionGranted by remember { mutableStateOf(hasMediaPermission()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionGranted = hasMediaPermission()
    }

    LaunchedEffect(Unit) {
        if (!permissionGranted) {
            permissionLauncher.launch(permissions)
        }
    }

    var currentScreen by remember { mutableStateOf(GalleryScreen.MAIN) }
    var currentTab by remember { mutableStateOf(GalleryTab.ALL) }
    var openedAlbum by remember { mutableStateOf<String?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }

    var allMedia by remember { mutableStateOf<List<MediaItemModel>>(emptyList()) }
    var trashedMedia by remember { mutableStateOf<List<MediaItemModel>>(emptyList()) }
    var hiddenMedia by remember { mutableStateOf<List<MediaItemModel>>(emptyList()) }

    var selectedUris by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    var pendingHideFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var pendingMoveUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pendingDeleteAlbum by remember { mutableStateOf<String?>(null) }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var albumToDelete by remember { mutableStateOf<AlbumGroup?>(null) }
    var albumDialogMode by remember { mutableStateOf<String?>(null) } // "new", "copy", "move"
    var newAlbumName by remember { mutableStateOf("") }

    var viewerState by remember { mutableStateOf<Pair<List<MediaItemModel>, Int>?>(null) }
    var editingMedia by remember { mutableStateOf<MediaItemModel?>(null) }

    LaunchedEffect(refreshTick, permissionGranted) {
        val loaded = withContext(Dispatchers.IO) {
            Triple(
                if (permissionGranted) MediaRepository.loadMedia(context, trashed = false) else emptyList(),
                if (permissionGranted) MediaRepository.loadMedia(context, trashed = true) else emptyList(),
                MediaRepository.loadHidden(context)
            )
        }
        allMedia = loaded.first
        trashedMedia = loaded.second
        hiddenMedia = loaded.third
    }

    val intentSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            if (pendingHideFiles.isNotEmpty()) {
                pendingHideFiles.forEach { it.delete() }
            }
            if (pendingMoveUris.isNotEmpty()) {
                pendingMoveUris.forEach { uri ->
                    try {
                        context.contentResolver.delete(uri, null, null)
                    } catch (_: Exception) {
                    }
                }
            }
        } else {
            if (pendingMoveUris.isNotEmpty()) {
                Toast.makeText(context, "Moved to album", Toast.LENGTH_SHORT).show()
            }
            pendingDeleteAlbum?.let { deletedName ->
                prefs.update { customAlbums = customAlbums - deletedName }
                if (openedAlbum == deletedName) openedAlbum = null
                Toast.makeText(context, "Album deleted", Toast.LENGTH_SHORT).show()
            }
        }
        pendingHideFiles = emptyList()
        pendingMoveUris = emptyList()
        pendingDeleteAlbum = null
        selectedUris = emptySet()
        refreshTick++
    }

    fun launchIntentSender(sender: IntentSender) {
        intentSenderLauncher.launch(IntentSenderRequest.Builder(sender).build())
    }

    fun navigateTo(screen: GalleryScreen) {
        currentScreen = screen
        selectedUris = emptySet()
        if (screen != GalleryScreen.MAIN) {
            openedAlbum = null
        }
    }

    val displayedMainMedia = remember(allMedia, currentTab, openedAlbum) {
        when {
            currentTab == GalleryTab.ALBUMS && openedAlbum != null ->
                allMedia.filter { it.bucket == openedAlbum }
            currentTab == GalleryTab.PHOTOS -> allMedia.filter { !it.isVideo }
            currentTab == GalleryTab.VIDEOS -> allMedia.filter { it.isVideo }
            else -> allMedia
        }
    }

    val currentList = when (currentScreen) {
        GalleryScreen.HIDDEN -> hiddenMedia
        GalleryScreen.RECENT -> trashedMedia
        else -> displayedMainMedia
    }

    val selectedItems = currentList.filter { it.uri in selectedUris }
    val selectedUriList = selectedItems.map { it.uri }

    fun copyItemsToAlbum(targetAlbum: String) {
        val itemsToCopy = selectedItems
        val cleanName = targetAlbum.trim().replace("/", "")
        if (cleanName.isEmpty() || itemsToCopy.isEmpty()) return
        scope.launch {
            withContext(Dispatchers.IO) {
                itemsToCopy.forEach { MediaRepository.copyToAlbum(context, it, cleanName) }
            }
            prefs.update { customAlbums = customAlbums + cleanName }
            selectedUris = emptySet()
            albumDialogMode = null
            newAlbumName = ""
            refreshTick++
            Toast.makeText(context, "Copied to $cleanName", Toast.LENGTH_SHORT).show()
        }
    }

    fun moveItemsToAlbum(targetAlbum: String) {
        val cleanName = targetAlbum.trim().replace("/", "")
        if (cleanName.isEmpty()) return
        val itemsToMove = selectedItems.filter { it.bucket != cleanName }
        if (itemsToMove.isEmpty()) {
            albumDialogMode = null
            newAlbumName = ""
            selectedUris = emptySet()
            Toast.makeText(context, "Already in $cleanName", Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            val copiedPairs = withContext(Dispatchers.IO) {
                itemsToMove.mapNotNull { item ->
                    MediaRepository.copyToAlbum(context, item, cleanName)?.let { newUri -> item to newUri }
                }
            }
            if (copiedPairs.isEmpty()) {
                Toast.makeText(context, "Could not move selected items", Toast.LENGTH_SHORT).show()
                return@launch
            }
            prefs.update { customAlbums = customAlbums + cleanName }
            pendingMoveUris = copiedPairs.map { it.second }
            albumDialogMode = null
            newAlbumName = ""
            val deleteRequest = MediaStore.createDeleteRequest(
                context.contentResolver,
                copiedPairs.map { it.first.uri }
            )
            launchIntentSender(deleteRequest.intentSender)
        }
    }

    fun requestDeleteAlbum(album: AlbumGroup) {
        if (album.items.isEmpty()) {
            prefs.update { customAlbums = customAlbums - album.name }
            if (openedAlbum == album.name) openedAlbum = null
            Toast.makeText(context, "Deleted album \"${album.name}\"", Toast.LENGTH_SHORT).show()
        } else {
            albumToDelete = album
        }
    }

    fun hideItems(items: List<MediaItemModel>) {
        if (items.isEmpty()) return
        scope.launch {
            val copiedFiles = withContext(Dispatchers.IO) {
                MediaRepository.hide(context, items)
            }
            if (copiedFiles.isEmpty()) {
                Toast.makeText(context, "Could not hide selected items", Toast.LENGTH_SHORT).show()
                return@launch
            }
            pendingHideFiles = copiedFiles
            val deleteRequest = MediaStore.createDeleteRequest(
                context.contentResolver,
                items.map { it.uri }
            )
            launchIntentSender(deleteRequest.intentSender)
        }
    }

    fun unhideItems(items: List<MediaItemModel>) {
        if (items.isEmpty()) return
        scope.launch {
            withContext(Dispatchers.IO) {
                items.forEach { MediaRepository.unhide(context, it) }
            }
            selectedUris = emptySet()
            refreshTick++
            Toast.makeText(context, "Restored to Ghost Gallery album", Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler(enabled = selectedUris.isNotEmpty() || currentScreen != GalleryScreen.MAIN || openedAlbum != null) {
        when {
            selectedUris.isNotEmpty() -> selectedUris = emptySet()
            currentScreen != GalleryScreen.MAIN -> navigateTo(GalleryScreen.MAIN)
            else -> openedAlbum = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            when (currentScreen) {
                GalleryScreen.SETTINGS -> {
                    SettingsScreen(
                        prefs = prefs,
                        onBack = { navigateTo(GalleryScreen.MAIN) }
                    )
                }

                GalleryScreen.HIDDEN_GATE -> {
                    PinLockScreen(
                        title = stringResource(R.string.hidden_gallery_title),
                        subtitle = "Enter Hidden Gallery PIN",
                        expectedPin = prefs.hiddenPin,
                        onSuccess = { currentScreen = GalleryScreen.HIDDEN },
                        onCancel = { navigateTo(GalleryScreen.MAIN) }
                    )
                }

                else -> {
                    // Top App Bar / Contextual Action Bar
                    Surface(
                        color = Color.Black.copy(alpha = 0.28f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selectedUris.isEmpty()) {
                                if (currentScreen == GalleryScreen.MAIN && openedAlbum == null) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, accent, CircleShape)
                                            .background(Color(0xFF0C0C12))
                                            .pointerInput(prefs.lockHidden, prefs.hiddenPin) {
                                                detectTapGestures(
                                                    onDoubleTap = {
                                                        val dest = if (prefs.lockHidden && prefs.hiddenPin.isNotEmpty()) {
                                                            GalleryScreen.HIDDEN_GATE
                                                        } else {
                                                            GalleryScreen.HIDDEN
                                                        }
                                                        navigateTo(dest)
                                                    }
                                                )
                                            }
                                            .testTag("logo_vault_trigger")
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.logo),
                                            contentDescription = "Ghost Gallery Logo (Double-tap for Hidden Gallery)",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = {
                                            if (currentScreen != GalleryScreen.MAIN) {
                                                navigateTo(GalleryScreen.MAIN)
                                            } else {
                                                openedAlbum = null
                                            }
                                        },
                                        modifier = Modifier.testTag("top_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Back",
                                            tint = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }

                                Spacer(Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            currentScreen == GalleryScreen.HIDDEN -> stringResource(R.string.hidden_gallery_title)
                                            currentScreen == GalleryScreen.RECENT -> stringResource(R.string.recently_deleted_title)
                                            openedAlbum != null -> openedAlbum!!
                                            else -> stringResource(R.string.app_name)
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (currentScreen == GalleryScreen.MAIN && openedAlbum == null) {
                                        Text(
                                            text = "Double-tap logo for vault",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.56f)
                                        )
                                    }
                                }

                                if (currentScreen == GalleryScreen.MAIN && openedAlbum != null) {
                                    val openedName = openedAlbum!!
                                    IconButton(
                                        onClick = {
                                            requestDeleteAlbum(
                                                AlbumGroup(
                                                    openedName,
                                                    allMedia.filter { it.bucket == openedName }
                                                )
                                            )
                                        },
                                        modifier = Modifier.testTag("delete_opened_album_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete album",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                } else if (currentScreen == GalleryScreen.MAIN) {
                                    IconButton(
                                        onClick = { navigateTo(GalleryScreen.RECENT) },
                                        modifier = Modifier.testTag("recent_deleted_button")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (trashedMedia.isNotEmpty()) {
                                                    Badge(containerColor = accent, contentColor = Color.Black) {
                                                        Text(trashedMedia.size.toString())
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Recently Deleted",
                                                tint = MaterialTheme.colorScheme.onBackground
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { navigateTo(GalleryScreen.SETTINGS) },
                                        modifier = Modifier.testTag("settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = "Settings",
                                            tint = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }
                            } else {
                                // Contextual Multi-Select Bar
                                IconButton(
                                    onClick = { selectedUris = emptySet() },
                                    modifier = Modifier.testTag("selection_clear_button")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear selection", tint = MaterialTheme.colorScheme.onBackground)
                                }
                                Text(
                                    text = "${selectedUris.size}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = accent,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        selectedUris = if (selectedUris.size == currentList.size) {
                                            emptySet()
                                        } else {
                                            currentList.map { it.uri }.toSet()
                                        }
                                    },
                                    modifier = Modifier.testTag("selection_all_button")
                                ) {
                                    Icon(Icons.Rounded.SelectAll, contentDescription = "Select all", tint = MaterialTheme.colorScheme.onBackground)
                                }
                                when (currentScreen) {
                                    GalleryScreen.MAIN -> {
                                        IconButton(
                                            onClick = { albumDialogMode = "copy" },
                                            modifier = Modifier.testTag("selection_copy_album_button")
                                        ) {
                                            Icon(Icons.Rounded.FolderCopy, contentDescription = "Copy to album", tint = MaterialTheme.colorScheme.onBackground)
                                        }
                                        IconButton(
                                            onClick = { albumDialogMode = "move" },
                                            modifier = Modifier.testTag("selection_move_album_button")
                                        ) {
                                            Icon(Icons.Rounded.DriveFileMove, contentDescription = "Move to album", tint = MaterialTheme.colorScheme.onBackground)
                                        }
                                        IconButton(
                                            onClick = { hideItems(selectedItems) },
                                            modifier = Modifier.testTag("selection_hide_button")
                                        ) {
                                            Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hide", tint = MaterialTheme.colorScheme.onBackground)
                                        }
                                        IconButton(
                                            onClick = { showDeleteDialog = true },
                                            modifier = Modifier.testTag("selection_delete_button")
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onBackground)
                                        }
                                    }
                                    GalleryScreen.HIDDEN -> {
                                        IconButton(
                                            onClick = { unhideItems(selectedItems) },
                                            modifier = Modifier.testTag("selection_unhide_button")
                                        ) {
                                            Icon(Icons.Rounded.Visibility, contentDescription = "Unhide", tint = MaterialTheme.colorScheme.onBackground)
                                        }
                                        IconButton(
                                            onClick = { showDeleteDialog = true },
                                            modifier = Modifier.testTag("selection_delete_hidden_button")
                                        ) {
                                            Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete forever", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    GalleryScreen.RECENT -> {
                                        IconButton(
                                            onClick = {
                                                val req = MediaStore.createTrashRequest(context.contentResolver, selectedUriList, false)
                                                launchIntentSender(req.intentSender)
                                            },
                                            modifier = Modifier.testTag("selection_restore_button")
                                        ) {
                                            Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore", tint = accent)
                                        }
                                        IconButton(
                                            onClick = { showDeleteDialog = true },
                                            modifier = Modifier.testTag("selection_delete_forever_button")
                                        ) {
                                            Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete forever", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }

                    if (currentScreen == GalleryScreen.MAIN && openedAlbum == null) {
                        TabRow(
                            selectedTabIndex = currentTab.ordinal,
                            containerColor = Color.Black.copy(alpha = 0.22f),
                            contentColor = accent,
                            indicator = { tabPositions ->
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[currentTab.ordinal]),
                                    color = accent
                                )
                            },
                            divider = { HorizontalDivider(color = Color.White.copy(alpha = 0.08f)) }
                        ) {
                            GalleryTab.entries.forEach { tabItem ->
                                val selected = currentTab == tabItem
                                Tab(
                                    selected = selected,
                                    onClick = {
                                        currentTab = tabItem
                                        openedAlbum = null
                                        selectedUris = emptySet()
                                    },
                                    text = {
                                        Text(
                                            text = tabItem.label,
                                            color = if (selected) accent else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    modifier = Modifier.testTag("tab_${tabItem.name.lowercase()}")
                                )
                            }
                        }
                    }

                    // Body Content
                    when {
                        currentScreen == GalleryScreen.MAIN && !permissionGranted -> {
                            EmptyStateView(
                                icon = Icons.Rounded.PhotoLibrary,
                                title = "Gallery Access Needed",
                                message = stringResource(R.string.permission_rationale),
                                actionLabel = stringResource(R.string.allow_access),
                                onAction = { permissionLauncher.launch(permissions) }
                            )
                        }

                        currentScreen == GalleryScreen.MAIN && currentTab == GalleryTab.ALBUMS && openedAlbum == null -> {
                            val grouped = allMedia.groupBy { it.bucket }
                            val albums = (grouped.map { (name, items) -> AlbumGroup(name, items) } +
                                prefs.customAlbums.filter { it !in grouped }.map { AlbumGroup(it, emptyList()) })
                                .sortedByDescending { it.items.size }

                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${albums.size} albums",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                    FilledTonalButton(
                                        onClick = { albumDialogMode = "new" },
                                        modifier = Modifier.testTag("new_album_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CreateNewFolder,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("+ New album")
                                    }
                                }

                                if (albums.isEmpty()) {
                                    EmptyStateView(
                                        icon = Icons.Rounded.Folder,
                                        title = "No Albums Yet",
                                        message = "Tap + New album to create a custom folder."
                                    )
                                } else {
                                    LazyVerticalGrid(
                                        columns = GridCells.Adaptive(minSize = 160.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(albums, key = { it.name }) { album ->
                                            AlbumCard(
                                                album = album,
                                                imageLoader = imageLoader,
                                                accent = accent,
                                                onClick = { openedAlbum = album.name },
                                                onDeleteClick = { requestDeleteAlbum(album) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        currentList.isEmpty() -> {
                            val (icon, title, msg) = when (currentScreen) {
                                GalleryScreen.HIDDEN -> Triple(
                                    Icons.Rounded.Lock,
                                    "Hidden Vault Empty",
                                    stringResource(R.string.empty_hidden_hint)
                                )
                                GalleryScreen.RECENT -> Triple(
                                    Icons.Rounded.AutoDelete,
                                    "Recently Deleted Empty",
                                    stringResource(R.string.empty_recent_hint)
                                )
                                else -> Triple(
                                    Icons.Rounded.PhotoLibrary,
                                    "Nothing Here Yet",
                                    stringResource(R.string.empty_gallery_hint)
                                )
                            }
                            EmptyStateView(icon = icon, title = title, message = msg)
                        }

                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 112.dp),
                                contentPadding = PaddingValues(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                itemsIndexed(currentList, key = { _, m -> m.uri.toString() }) { index, media ->
                                    val isSelected = media.uri in selectedUris
                                    fun toggleSelection() {
                                        selectedUris = if (isSelected) selectedUris - media.uri else selectedUris + media.uri
                                    }

                                    MediaGridTile(
                                        media = media,
                                        imageLoader = imageLoader,
                                        isSelected = isSelected,
                                        accent = accent,
                                        onClick = {
                                            if (selectedUris.isNotEmpty()) {
                                                toggleSelection()
                                            } else {
                                                viewerState = currentList to index
                                            }
                                        },
                                        onLongClick = { toggleSelection() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Delete Confirmation Dialog
        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                containerColor = Color(0xFF171722),
                title = { Text("Delete ${selectedItems.size} item(s)?", color = Color.White) },
                text = {
                    Text(
                        text = when (currentScreen) {
                            GalleryScreen.MAIN -> "Temporary Delete moves items to Recently Deleted for 30 days. Permanent Delete removes them immediately."
                            GalleryScreen.HIDDEN -> "Permanently remove selected items from your Hidden Vault?"
                            else -> "Permanently delete selected items forever? This cannot be undone."
                        },
                        color = Color.White.copy(alpha = 0.78f)
                    )
                },
                confirmButton = {
                    Column(horizontalAlignment = Alignment.End) {
                        if (currentScreen == GalleryScreen.MAIN) {
                            TextButton(
                                onClick = {
                                    showDeleteDialog = false
                                    val req = MediaStore.createTrashRequest(
                                        context.contentResolver,
                                        selectedUriList,
                                        true
                                    )
                                    launchIntentSender(req.intentSender)
                                },
                                modifier = Modifier.testTag("temporary_delete_confirm")
                            ) {
                                Text("Temporary Delete", color = accent)
                            }
                        }
                        TextButton(
                            onClick = {
                                showDeleteDialog = false
                                if (currentScreen == GalleryScreen.HIDDEN) {
                                    selectedItems.forEach { it.file?.delete() }
                                    selectedUris = emptySet()
                                    refreshTick++
                                } else {
                                    val req = MediaStore.createDeleteRequest(
                                        context.contentResolver,
                                        selectedUriList
                                    )
                                    launchIntentSender(req.intentSender)
                                }
                            },
                            modifier = Modifier.testTag("permanent_delete_confirm")
                        ) {
                            Text("Permanent Delete", color = MaterialTheme.colorScheme.error)
                        }
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text("Cancel")
                        }
                    }
                }
            )
        }

        // New Album / Copy to Album / Move to Album Dialog
        albumDialogMode?.let { mode ->
            AlertDialog(
                onDismissRequest = { albumDialogMode = null; newAlbumName = "" },
                containerColor = Color(0xFF171722),
                title = {
                    Text(
                        text = when (mode) {
                            "new" -> "Create New Album"
                            "move" -> "Move to Album"
                            else -> "Copy to Album"
                        },
                        color = Color.White
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (mode != "new") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val isCopy = mode == "copy"
                                Surface(
                                    onClick = { albumDialogMode = "copy" },
                                    color = if (isCopy) accent else Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Copy",
                                        color = if (isCopy) Color.Black else Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                                Surface(
                                    onClick = { albumDialogMode = "move" },
                                    color = if (!isCopy) accent else Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Move",
                                        color = if (!isCopy) Color.Black else Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                            val existingAlbums = (prefs.customAlbums + allMedia.map { it.bucket }).toSortedSet()
                            existingAlbums.forEach { albumName ->
                                Surface(
                                    onClick = {
                                        if (mode == "move") moveItemsToAlbum(albumName)
                                        else copyItemsToAlbum(albumName)
                                    },
                                    color = Color.White.copy(alpha = 0.06f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Folder,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(albumName, color = Color.White)
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                        OutlinedTextField(
                            value = newAlbumName,
                            onValueChange = { newAlbumName = it },
                            singleLine = true,
                            label = { Text("New album name") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val cleaned = newAlbumName.trim().replace("/", "")
                            if (cleaned.isNotEmpty()) {
                                when (mode) {
                                    "new" -> {
                                        prefs.update { customAlbums = customAlbums + cleaned }
                                        albumDialogMode = null
                                        newAlbumName = ""
                                    }
                                    "move" -> moveItemsToAlbum(cleaned)
                                    else -> copyItemsToAlbum(cleaned)
                                }
                            }
                        }
                    ) {
                        Text(
                            when (mode) {
                                "new" -> "Create"
                                "move" -> "Move Here"
                                else -> "Copy Here"
                            }
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { albumDialogMode = null; newAlbumName = "" }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Delete Album Confirmation Dialog
        albumToDelete?.let { targetAlbum ->
            AlertDialog(
                onDismissRequest = { albumToDelete = null },
                containerColor = Color(0xFF171722),
                title = { Text("Delete album \"${targetAlbum.name}\"?", color = Color.White) },
                text = {
                    Text(
                        text = "This album contains ${targetAlbum.items.size} item(s). Choose whether to move its items to Recently Deleted or permanently delete them.",
                        color = Color.White.copy(alpha = 0.78f)
                    )
                },
                confirmButton = {
                    Column(horizontalAlignment = Alignment.End) {
                        TextButton(
                            onClick = {
                                val albumName = targetAlbum.name
                                val uris = targetAlbum.items.map { it.uri }
                                albumToDelete = null
                                pendingDeleteAlbum = albumName
                                val req = MediaStore.createTrashRequest(context.contentResolver, uris, true)
                                launchIntentSender(req.intentSender)
                            },
                            modifier = Modifier.testTag("delete_album_trash_confirm")
                        ) {
                            Text("Move items to Trash", color = accent)
                        }
                        TextButton(
                            onClick = {
                                val albumName = targetAlbum.name
                                val uris = targetAlbum.items.map { it.uri }
                                albumToDelete = null
                                pendingDeleteAlbum = albumName
                                val req = MediaStore.createDeleteRequest(context.contentResolver, uris)
                                launchIntentSender(req.intentSender)
                            },
                            modifier = Modifier.testTag("delete_album_permanent_confirm")
                        ) {
                            Text("Delete Forever", color = MaterialTheme.colorScheme.error)
                        }
                        TextButton(onClick = { albumToDelete = null }) {
                            Text("Cancel")
                        }
                    }
                }
            )
        }

        // Full-Screen Photo/Video Viewer
        viewerState?.let { (items, startIndex) ->
            MediaViewerScreen(
                items = items,
                initialIndex = startIndex,
                imageLoader = imageLoader,
                sourceScreen = currentScreen,
                onClose = { viewerState = null },
                onDelete = { item ->
                    viewerState = null
                    selectedUris = setOf(item.uri)
                    showDeleteDialog = true
                },
                onHide = { item ->
                    viewerState = null
                    hideItems(listOf(item))
                },
                onUnhide = { item ->
                    viewerState = null
                    unhideItems(listOf(item))
                },
                onRestore = { item ->
                    viewerState = null
                    val req = MediaStore.createTrashRequest(
                        context.contentResolver,
                        listOf(item.uri),
                        false
                    )
                    launchIntentSender(req.intentSender)
                },
                onCopyToAlbum = { item ->
                    viewerState = null
                    selectedUris = setOf(item.uri)
                    albumDialogMode = "copy"
                },
                onMoveToAlbum = { item ->
                    viewerState = null
                    selectedUris = setOf(item.uri)
                    albumDialogMode = "move"
                },
                onEdit = { item ->
                    viewerState = null
                    editingMedia = item
                }
            )
        }

        // Photo or Video Editor
        editingMedia?.let { media ->
            if (media.isVideo) {
                VideoEditorScreen(
                    media = media,
                    onClose = { editingMedia = null },
                    onSaved = {
                        editingMedia = null
                        refreshTick++
                    }
                )
            } else {
                PhotoEditorScreen(
                    media = media,
                    onClose = { editingMedia = null },
                    onSaved = {
                        editingMedia = null
                        refreshTick++
                    }
                )
            }
        }
    }
}

@Composable
private fun AlbumCard(
    album: AlbumGroup,
    imageLoader: ImageLoader,
    accent: Color,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF151520),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onDeleteClick
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (album.coverUri != null) {
                AsyncImage(
                    model = album.coverUri,
                    contentDescription = album.name,
                    imageLoader = imageLoader,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.7f),
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.58f))
                    .testTag("delete_album_${album.name}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete album ${album.name}",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
                    .padding(10.dp)
            ) {
                Column {
                    Text(
                        text = album.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${album.items.size} items",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaGridTile(
    media: MediaItemModel,
    imageLoader: ImageLoader,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(4.dp))
            .then(
                if (isSelected) Modifier.border(2.5.dp, accent, RoundedCornerShape(4.dp))
                else Modifier
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        AsyncImage(
            model = media.uri,
            contentDescription = media.name,
            imageLoader = imageLoader,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (media.isVideo) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Video",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                if (media.durationMs > 0L) {
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = MediaRepository.formatDuration(media.durationMs),
                        fontSize = 10.sp,
                        color = Color.White
                    )
                }
            }
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(accent.copy(alpha = 0.28f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = Color.Black,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyStateView(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.72f),
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier.testTag("empty_state_action_button")
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
