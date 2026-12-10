package com.ghost.gallery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.ghost.gallery.data.PrefsStore
import com.ghost.gallery.ui.screens.GhostGalleryRoot
import com.ghost.gallery.ui.theme.GhostGalleryTheme

class MainActivity : ComponentActivity() {

    private var backgroundedAtMs = 0L
    private var appUnlocked by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = PrefsStore(this)

        setContent {
            GhostGalleryTheme(
                accentColor = Color(prefs.accentColor),
                textColor = Color(prefs.textColor)
            ) {
                GhostGalleryRoot(
                    prefs = prefs,
                    appUnlocked = appUnlocked,
                    onUnlockApp = { appUnlocked = true }
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        backgroundedAtMs = System.currentTimeMillis()
    }

    override fun onStart() {
        super.onStart()
        if (backgroundedAtMs > 0L && System.currentTimeMillis() - backgroundedAtMs > 30_000L) {
            appUnlocked = false
        }
    }
}
