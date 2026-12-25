# UniLoader — Universal Android Video & Audio Downloader

Standalone **Android APK** built with **Kotlin + Jetpack Compose (Material 3) + embedded `yt-dlp` & `FFmpeg`** (`youtubedl-android 0.18.1`).  
**No Termux required** — anyone can install the APK and start downloading!

## Features
- **All-in-one site support**: YouTube, Instagram, Facebook, TikTok, X (Twitter), SoundCloud, and 1000+ sites supported by `yt-dlp`
- **Share-Sheet integration**: Tap *Share → UniLoader* directly from any app
- **Direct Gallery Save (MediaStore)**: Saves straight into `Movies/UniLoader` (videos), `Music/UniLoader` (audio), or `Download/UniLoader` — shows up immediately in Gallery / Photos on Android 7–15
- **Formats & Quality**:
  - Video MP4: `360p`, `480p`, `720p` (default, single-stream low-RAM), `1080p`, `Best / 4K`
  - Audio: `MP3 320k`, `MP3 192k`, `M4A` (with embedded thumbnail & metadata)
  - Video Clip (`-c copy` no re-encoding, Start–End time)
  - Optional Subtitles (`en,hi`) & Full Playlist queue
- **Background Downloads**: Foreground service with live progress notification + Cancel button (1 download at a time, optimized for 4GB RAM)
- **Instagram Cookies & Auto Fallback**: Import/paste `cookies.txt` in Settings + automatic public/mobile-UA fallback
- **In-app `yt-dlp` Updater**: Update `Stable` / `Nightly` directly in Settings
- **Queue & Library**: View progress, Open/Play, Share, or Delete saved files

## How to Build the Shareable `.apk` (Free via GitHub Actions)

1. Push this folder to a GitHub repository:
   ```bash
   cd /data/user/0/ai.antigem/files/home/.gemini/antigravity-cli/scratch/UniLoader
   gh auth login
   git init -b main
   git add .
   git commit -m "Initial UniLoader Android app"
   gh repo create UniLoader --public --source=. --push
   ```
2. Open your repo on GitHub → **Actions** tab → wait for **Build Android APK** to finish (~5–8 min).
3. Download **`UniLoader-APKs`** zip artifact:
   - `app-arm64-v8a-release.apk` — best/smallest APK for modern Android phones
   - `app-universal-release.apk` — works on any Android phone (share this link/file with anyone!)
