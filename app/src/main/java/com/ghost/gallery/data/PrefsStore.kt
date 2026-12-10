package com.ghost.gallery.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class PrefsStore(context: Context) {
    private val sp = context.getSharedPreferences("ghost_gallery_prefs", Context.MODE_PRIVATE)

    // Migrate legacy single PIN if present
    private val legacyPin = sp.getString("pin", "") ?: ""

    var appPin by mutableStateOf(sp.getString("appPin", legacyPin) ?: "")
        private set
    var hiddenPin by mutableStateOf(sp.getString("hiddenPin", legacyPin) ?: "")
        private set
    var lockApp by mutableStateOf(sp.getBoolean("lockApp", false))
        private set
    var lockHidden by mutableStateOf(sp.getBoolean("lockHidden", false))
        private set
    var bgColor by mutableIntStateOf(sp.getInt("bgColor", 0xFF9D00FF.toInt()))
        private set
    var presetIndex by mutableIntStateOf(sp.getInt("presetIndex", 0))
        private set
    var blurWallpaper by mutableStateOf(sp.getBoolean("blurWallpaper", false))
        private set
    var hasCustomWallpaper by mutableStateOf(sp.getBoolean("hasCustomWallpaper", false))
        private set
    var wallpaperStamp by mutableLongStateOf(sp.getLong("wallpaperStamp", 0L))
        private set
    var accentColor by mutableIntStateOf(sp.getInt("accentColor", 0xFF00F5FF.toInt()))
        private set
    var textColor by mutableIntStateOf(sp.getInt("textColor", 0xFFFFFFFF.toInt()))
        private set
    var useCustomGradient by mutableStateOf(sp.getBoolean("useCustomGradient", false))
        private set
    var gradientStart by mutableIntStateOf(sp.getInt("gradientStart", 0xFF9D00FF.toInt()))
        private set
    var gradientEnd by mutableIntStateOf(sp.getInt("gradientEnd", 0xFF00F5FF.toInt()))
        private set
    var gradientDirection by mutableIntStateOf(sp.getInt("gradientDirection", 0))
        private set
    var customAlbums by mutableStateOf<Set<String>>(
        sp.getStringSet("customAlbums", emptySet())?.toSet() ?: emptySet()
    )
        private set

    fun update(block: EditorScope.() -> Unit) {
        val scope = EditorScope()
        scope.block()
        sp.edit()
            .putString("appPin", appPin)
            .putString("hiddenPin", hiddenPin)
            .putBoolean("lockApp", lockApp)
            .putBoolean("lockHidden", lockHidden)
            .putInt("bgColor", bgColor)
            .putInt("presetIndex", presetIndex)
            .putBoolean("blurWallpaper", blurWallpaper)
            .putBoolean("hasCustomWallpaper", hasCustomWallpaper)
            .putLong("wallpaperStamp", wallpaperStamp)
            .putInt("accentColor", accentColor)
            .putInt("textColor", textColor)
            .putBoolean("useCustomGradient", useCustomGradient)
            .putInt("gradientStart", gradientStart)
            .putInt("gradientEnd", gradientEnd)
            .putInt("gradientDirection", gradientDirection)
            .putStringSet("customAlbums", customAlbums)
            .apply()
    }

    inner class EditorScope {
        var appPin: String
            get() = this@PrefsStore.appPin
            set(value) { this@PrefsStore.appPin = value }

        var hiddenPin: String
            get() = this@PrefsStore.hiddenPin
            set(value) { this@PrefsStore.hiddenPin = value }

        var lockApp: Boolean
            get() = this@PrefsStore.lockApp
            set(value) { this@PrefsStore.lockApp = value }

        var lockHidden: Boolean
            get() = this@PrefsStore.lockHidden
            set(value) { this@PrefsStore.lockHidden = value }

        var bgColor: Int
            get() = this@PrefsStore.bgColor
            set(value) { this@PrefsStore.bgColor = value }

        var presetIndex: Int
            get() = this@PrefsStore.presetIndex
            set(value) { this@PrefsStore.presetIndex = value }

        var blurWallpaper: Boolean
            get() = this@PrefsStore.blurWallpaper
            set(value) { this@PrefsStore.blurWallpaper = value }

        var hasCustomWallpaper: Boolean
            get() = this@PrefsStore.hasCustomWallpaper
            set(value) { this@PrefsStore.hasCustomWallpaper = value }

        var wallpaperStamp: Long
            get() = this@PrefsStore.wallpaperStamp
            set(value) { this@PrefsStore.wallpaperStamp = value }

        var accentColor: Int
            get() = this@PrefsStore.accentColor
            set(value) { this@PrefsStore.accentColor = value }

        var textColor: Int
            get() = this@PrefsStore.textColor
            set(value) { this@PrefsStore.textColor = value }

        var useCustomGradient: Boolean
            get() = this@PrefsStore.useCustomGradient
            set(value) { this@PrefsStore.useCustomGradient = value }

        var gradientStart: Int
            get() = this@PrefsStore.gradientStart
            set(value) { this@PrefsStore.gradientStart = value }

        var gradientEnd: Int
            get() = this@PrefsStore.gradientEnd
            set(value) { this@PrefsStore.gradientEnd = value }

        var gradientDirection: Int
            get() = this@PrefsStore.gradientDirection
            set(value) { this@PrefsStore.gradientDirection = value }

        var customAlbums: Set<String>
            get() = this@PrefsStore.customAlbums
            set(value) { this@PrefsStore.customAlbums = value }
    }
}
