# Sonora — Android Music Player

A modern dark-themed Android music player built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Android Media3 / ExoPlayer**, **Room**, **DataStore**, **Coil**, and **Retrofit**.

## Features

- **Luxury Dark Audio UI** — Obsidian charcoal surfaces, electric emerald accents, `Space Grotesk` + `Plus Jakarta Sans` typography, album-tinted gradients, and adaptive layout (bottom `NavigationBar` on phones, `NavigationRail` on tablets/foldables).
- **Background Playback (Media3)** — Single shared `ExoPlayer` hosted inside `SonoraPlaybackService` (`MediaSessionService`) with audio focus, Bluetooth/wired headset support, becoming-noisy handling, and notification/lock-screen controls.
- **Immersive Now Playing Screen** — Full-screen modal with horizontal artwork swipe gestures (Next/Previous), interactive scrubber, Shuffle, Repeat (Off / All / One), queue management, audio quality badge, and lyrics view.
- **Offline Music Library** — Import local `MP3`, `FLAC`, `WAV`, or `M4A` files using the zero-permission Android Storage Access Framework (`OpenMultipleDocuments`), manage offline storage usage, and play bundled licensed ambient sample WAV tracks completely offline.
- **Spotify-Style Library & Playlists** — Create, rename, delete, reorder, shuffle, sort, and filter playlists, liked songs, albums, artists, and local music persisted with Room.
- **Login-Free YouTube Search** — Search your local/offline library instantly and tap **Search on YouTube** to open official YouTube results directly with zero sign-in, zero API keys, and zero quota limits.
- **YouTube Audio Downloads (yt-dlp)** — Paste a YouTube / YouTube Music link on the **Downloads** tab, tap the download icon in the in-app YouTube browser, or **Share → Sonora** from the YouTube app. Audio is fetched with [yt-dlp](https://github.com/yt-dlp/yt-dlp) (bundled via [youtubedl-android](https://github.com/JunkFood02/youtubedl-android)), saved as M4A/Opus with cover art, and added to your library for offline playback. Live progress, cancel/retry, download notifications, and a one-tap **Update yt-dlp** (it also auto-updates every few days, since YouTube changes often). Only download content you have the rights to.

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge host activity
├── SonoraApplication.kt             # AppContainer & notification channel
├── di/AppContainer.kt               # Constructor-injection dependency graph
├── data/
│   ├── local/                       # Room entities, DAOs, database, WAV synthesizer
│   ├── preferences/                 # DataStore user & playback preferences
│   └── repository/                  # Unified MusicRepository
├── playback/
│   ├── SonoraPlaybackService.kt     # Media3 MediaSessionService
│   └── PlaybackController.kt        # MediaController state & queue bridge
└── ui/
    ├── theme/                       # Color, Type, Theme tokens
    ├── components/                  # ArtworkImage, MiniPlayer, TrackRowItem, Dialogs
    ├── screens/                     # Home, Explore, Library, PlaylistDetail, Downloads, NowPlaying
    ├── SonoraViewModel.kt           # Reactive StateFlow ViewModel
    └── SonoraApp.kt                 # Adaptive navigation shell
```

## Cloning & Opening in Android Studio

```bash
git clone <your-repo-url>
cd <repo-folder>
```

1. Open the project folder in **Android Studio** (JDK 21 recommended — Robolectric unit tests on SDK 36 need Java 21).
2. Let Gradle sync all dependencies automatically.
3. Click **Run** on an Android device or emulator (Android 8.0+ recommended). No API keys or `.env` configuration needed.

## Local Builds

```bash
# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew :app:testDebugUnitTest

# Build release APK (requires signing env vars)
./gradlew assembleRelease
```

## GitHub Actions CI/CD & Automatic APK Downloads

Workflow file: `.github/workflows/android-build.yml`

### Triggers
- Push to `main`
- Pull requests targeting `main`
- Manual run from **Actions → Sonora Android CI/CD → Run workflow**
- Version tag push matching `v*` (e.g., `v1.0.0`)

### Downloading Your Built APK
1. Open your repository on **GitHub**.
2. Click the **Actions** tab.
3. Open the latest green workflow run.
4. Scroll to **Artifacts** and download **`SONORA-debug-apk`** (retained for 14 days).
5. Transfer and install the APK on your Android phone.

### Configuring Release Signing Secrets
Add these secrets in **GitHub → Settings → Secrets and variables → Actions**:

| Secret Name | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded contents of your `.jks` upload keystore |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Key alias (default expected by `app/build.gradle.kts`: `upload`) |
| `ANDROID_KEY_PASSWORD` | Key password |

To encode your keystore without committing it:
```bash
base64 -w 0 my-upload-key.jks
```

### Creating a New Version Release

```bash
git tag v1.0.0
git push origin v1.0.0
```

GitHub Actions automatically runs unit tests, decodes your signing keystore securely, builds the signed release APK, uploads **`SONORA-release-apk`**, and publishes a **GitHub Release** with the APK attached and generated release notes.
