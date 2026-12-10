# Ghost Gallery

A dark-themed, privacy-first Android gallery app built with Kotlin, Jetpack Compose, Coil, and Jetpack Media3 (`minSdk 30`).

## Features

- **Core Gallery**: **All**, **Photos**, **Videos**, and **Albums** tabs, long-press multi-select, `+ New album`, and copy selected items into any album.
- **Hidden Gallery**: Double-tap the skull-in-helmet logo at the top-left to open your private vault stored in app-private storage (`filesDir/hidden`). View, unhide, or permanently delete hidden items.
- **Separate PIN Locks**: Independent on/off switches and separate 4-digit PINs for **App Lock** and **Hidden Gallery**, with auto-relock after 30 seconds in the background.
- **Safe Delete & Recently Deleted**: Choose between **Temporary Delete** (moves items to Recently Deleted for 30 days with Restore) and **Permanent Delete**.
- **Media Viewer & In-App Player**: Swipe between photos and videos, pinch/double-tap to zoom photos, play videos directly inside the app with Media3 ExoPlayer (play, pause, seek), and access **Share**, **Edit**, **Delete**, and **More** (*Set as wallpaper*, *Copy to album*, *Hide*).
- **iPhone-Style Photo Editor**: 9 live-thumbnail filters (`Original`, `B&W`, `Vivid`, `Warm`, `Cool`, `Vintage`, `Fade`, `Noir`, `Neon`), Brightness/Contrast/Saturation/Warmth adjustments with Reset, finger drawing with undo, draggable multi-font text overlays, crop presets (`1:1`, `4:5`, `16:9`, `9:16`), rotate, flip, and non-destructive save to the **Ghost Gallery** album.
- **Phase 1 Video Editor**: Trim start/end timestamps, mute audio, apply video looks (`Original`, `B&W`, `Bright`, `Contrast`, `Vivid`), and export via Media3 Transformer to the **Ghost Gallery** album.
- **Themes & Wallpapers**: Neon background colors, built-in gradient presets, custom photo wallpaper with Android 12+ blur toggle, accent color palette, and live custom gradient builder.

## Building the APK

### Option 1: GitHub Actions (from your phone)
1. Download/export this project as a ZIP from AI Studio (or clone the repository).
2. Create a repository on GitHub and upload all files from the project root (including the hidden `.github/workflows/build.yml` folder).
3. Open the **Actions** tab on GitHub and run **Build APK** (or push to trigger it automatically).
4. Download the **GhostGallery-APK** artifact and install `app-debug.apk`.

### Option 2: Android Studio
1. Open the project root folder in Android Studio.
2. Run **Build → Build APK(s)** or run directly onto a device (`minSdk 30` / Android 11+).

## How to Update Later (Important: Fixed Signing Key)

Android only allows a new APK to install **over** an existing app (keeping your Hidden Gallery files and settings intact) if the new APK is signed with the **exact same signing key (`keystore`)** as the installed version.

- Keep `debug.keystore` safe and reuse the same keystore for future builds (or configure a fixed release keystore in `app/build.gradle.kts` / GitHub Secrets).
- If you build with a different keystore or uninstall the app first, Android will reject the update or delete the app's private `filesDir/hidden` folder.
- When releasing an update, increment `versionCode` and `versionName` in `app/build.gradle.kts` before building.

## Future Ideas Roadmap
- Disguised calculator app icon alias
- Decoy gallery with fake PIN
- Biometric / fingerprint unlock
- Intruder selfie on failed PIN attempts
- File-level encryption for hidden vault items
- Phase 2 video editor features (text, stickers, speed control, transitions, cutout, music)
