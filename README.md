<div align="center">
  <h1>Trubble</h1>
  <p><strong>Music Beyond Limits</strong></p>
  <p>A lightweight, ad-free, high-performance Android music streaming and offline audio player built with Kotlin, Jetpack Compose, and Media3 ExoPlayer.</p>

  <p>
    <a href="https://github.com/deepakmalviya78533-star/Trubble/releases/latest">
      <img src="https://img.shields.io/badge/Download-Latest_APK-6366F1?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest APK" />
    </a>
    <a href="https://github.com/deepakmalviya78533-star/Trubble/releases">
      <img src="https://img.shields.io/github/v/release/deepakmalviya78533-star/Trubble?style=for-the-badge&color=818CF8&label=Version" alt="Latest Release" />
    </a>
    <img src="https://img.shields.io/badge/Android-8.0%2B-121216?style=for-the-badge&logo=android&logoColor=6366F1" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/License-MIT-121216?style=for-the-badge&logo=open-source-initiative&logoColor=818CF8" alt="License" />
  </p>
</div>

---

## Table of Contents

1. [About Trubble](#about-trubble)
2. [Key Features](#key-features)
3. [System Requirements](#system-requirements)
4. [Installation & Updating](#installation--updating)
5. [How to Use Trubble (Complete Guide)](#how-to-use-trubble-complete-guide)
6. [Permissions & Privacy](#permissions--privacy)
7. [Troubleshooting & FAQ](#troubleshooting--faq)
8. [Tech Stack](#tech-stack)
9. [Copyright, Trademarks & DMCA Disclaimer](#copyright-trademarks--dmca-disclaimer)
10. [License](#license)
11. [Support & Bug Reports](#support--bug-reports)

---

## About Trubble

**Trubble** is a modern Android music application designed for smooth, uninterrupted listening on both flagship and budget smartphones (2GB–3GB RAM). Styled in an **Obsidian AMOLED Black (`#09090B`)** and **Titanium Silver Grey (`#D4D4D8`)** Liquid Glass theme, Trubble streams full-length audio via **YouTube Music InnerTube** and **NewPipeExtractor**, plus automatic local device audio playback.

---

## Key Features

- **Full-Length Catalog & Playback:** Fetches discovery feeds, charts, new releases, radio queues, and search results via **YouTube Music InnerTube** with **NewPipeExtractor** stream resolution.
- **Zero-Login Instant Sync:** Automatically assigns a persistent device session backed by Firebase Realtime Database (with offline caching) to save your Liked Songs, Playlists, Recently Played history, and exact playback resume position.
- **Dynamic Cover-Art Backdrop:** Extracts dominant colors from the active track's artwork to create a smooth, GPU-friendly color-adaptive glow behind the player.
- **Time-Synced Lyrics:** Real-time auto-scrolling `.lrc` lyrics powered by **LRCLIB** with YouTube Music native lyrics fallback and tap-to-seek support.
- **Automatic Local Audio Scanner:** Detects and organizes `.mp3`, `.m4a`, `.wav`, `.flac`, `.aac`, and `.ogg` files stored on your phone for offline listening.
- **Pro Audio Suite:** Includes Equalizer presets, Crossfade (`0–12s`), Playback Speed (`0.5x–2.0x`), 1-tap **Slowed + Reverb**, and a **Sleep Timer** with a smooth 10-second volume fade-out.
- **Smart Auto-Play & Song Radio:** Generates a continuous queue of similar tracks automatically so your music never stops.
- **60FPS Low-End Optimization:** Built around a single shared `ExoPlayer` instance, isolated seekbar recomposition, downsampled Coil image caching, and lightweight GPU animations.

---

## System Requirements

| Requirement | Minimum Supported |
| :--- | :--- |
| **Operating System** | Android 8.0 (Oreo / API 26) or higher |
| **RAM** | 2 GB minimum (optimized for low-end devices) |
| **Storage** | ~40 MB free internal storage |
| **Internet** | Required for online streaming, search, and lyrics (not needed for Local Audio) |

---

## Installation & Updating

### Fresh Install
1. Open the [**Latest Release**](https://github.com/deepakmalviya78533-star/Trubble/releases/latest) page on your Android phone.
2. Under **Assets**, tap `Trubble.apk` to download it.
3. Open your phone's **Files / Downloads** app and tap `Trubble.apk`.
4. If Android asks for permission, tap **Settings** → enable **Allow from this source** (Install Unknown Apps), then go back and tap **Install**.
5. Once installed, open **Trubble** and start listening immediately.

### How to Update
- Download the newer `Trubble.apk` from Releases and install it directly over your existing app. Your Liked Songs, Playlists, and Settings will remain intact—no need to uninstall first.

---

## How to Use Trubble (Complete Guide)

### 1. First Launch (No Sign-Up Needed)
- Open the app. You do not need to enter an email, password, or OTP.
- On launch, Trubble automatically links your device to sync your library and playback state.
- When prompted, tap **Allow** for **Notifications** (so playback controls show on your lock screen) and **Music & Audio** (if you want to play offline files stored on your phone).

### 2. Discovering & Searching Music
- **Quick Filters & Moods:** Use the category pills (`All`, `Music`, `Bollywood`, `Punjabi`, `Lo-Fi`, etc.) to switch vibes instantly. Every section automatically filters duplicates so tracks don't repeat.
- **Smart Search:** Open the **Search** tab, type any song name, artist, album, or playlist, and tap a track to start playing immediately. When the search bar is empty, browse curated genres and moods.

### 3. Player Controls & Gestures
- **Open Full Player:** Tap the floating **Mini Player** bar at the bottom to expand into the full Now Playing screen.
- **Swipe to Skip:** Swipe **left or right** directly on the album cover art (or on the floating Mini Player) to jump to the Next or Previous track.
- **Double-Tap to Like:** Double-tap the album cover art to add or remove the track from your **Liked Songs**.
- **Minimize Player:** Swipe down on the Now Playing screen or tap the top-left chevron arrow.
- **Playback Modes:** Use the bottom icons to toggle **Shuffle**, **Repeat Off / Repeat All / Repeat One**, and view or reorder your **Up Next Queue**.

### 4. Using Synced Lyrics
- While a song is playing, tap the **Lyrics** button on the Now Playing screen.
- Lyrics scroll automatically in sync with the audio.
- **Tap any line** in the lyrics view to jump the song straight to that exact timestamp.

### 5. Song Radio, Equalizer, Speed & Sleep Timer
Open the **3-dot menu (`⋮`)** on the Now Playing screen or go to **Settings** to access pro controls:
- **Go to Song Radio:** Replaces the upcoming queue with tracks matching the mood and genre of the current song.
- **Equalizer:** Pick from built-in sound presets (Bass Boost, Pop, Rock, Vocal, Flat) to match your earphones or speaker.
- **Speed & Slowed + Reverb:** Adjust playback speed between `0.5x` and `2.0x`, or toggle **Slowed + Reverb** in a single tap.
- **Crossfade:** Blend the end of one track smoothly into the start of the next (`0` to `12` seconds).
- **Sleep Timer:** Choose a preset (`5m` to `60m`), a custom time, or **End of Song**. Audio volume gently fades out over the final 10 seconds before pausing automatically.
- **Car / Focus Mode:** Switch to oversized, high-contrast Play/Pause/Next buttons for effortless control while traveling or at night.
- **Share Song Card:** Export a clean Obsidian-Indigo artwork card of your current song to share on WhatsApp Status or Instagram Stories.

### 6. Playing Local Phone Audio (Offline)
1. Go to the **Library** tab and select **Local Audio**.
2. Grant the **Music & Audio / Storage** permission when asked.
3. Trubble automatically scans your device using Android `MediaStore` (skipping short notification tones under 15 seconds) and lists all your offline audio files.
4. Pull down to refresh anytime you download new `.mp3` or audio files to your phone. Local tracks work 100% offline with full queue, shuffle, and equalizer support.

### 7. Creating Custom Playlists
- Open the **Library** tab and tap **`+` (Create Playlist)**.
- Give your playlist a name and add songs from any track's `⋮` menu (**Add to Playlist**).
- All your **Liked Songs** and custom playlists are saved locally and backed up automatically to your device profile.

---

## Permissions & Privacy

Trubble requests only the permissions required for core playback and device features:

| Permission | Purpose | Required? |
| :--- | :--- | :--- |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Streaming music, fetching metadata/lyrics, and syncing library | Yes |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keeps music playing when the screen is off or you switch apps | Yes |
| `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE` (Android 12 & below) | Scans and plays offline audio files stored locally on your device | Optional (only for Local Audio) |
| `POST_NOTIFICATIONS` (Android 13+) | Displays lock-screen media controls and optional music reminders | Optional |

### Data & Privacy Note
- **No Personal Account Data:** Trubble does not ask for your name, email address, phone number, or passwords.
- **Device Sync Storage:** To preserve your playlists, liked tracks, and resume state across sessions, Trubble stores a device-scoped identifier, basic device/network metadata, and your app library inside Firebase Realtime Database.
- **Local Files Stay Local:** Offline audio files scanned via `MediaStore` are played strictly on-device and are never uploaded to any server.

---

## Troubleshooting & FAQ

- **A song fails to play or shows a retry error:**
  Check your internet connection and tap **Retry**. Trubble automatically switches across multiple stream resolvers if a source is temporarily throttled. If a track is region-restricted, try another version from Search.
- **Playback stops when the screen turns off:**
  Go to your phone's **Settings → Apps → Trubble → Battery** and select **Unrestricted** (or disable Battery Optimization / Background Freeze on ColorOS, MIUI, Realme UI, and OneUI devices).
- **Local songs are not showing up:**
  Open **Library → Local Audio**, make sure the audio permission is granted, and pull down to refresh. Audio clips shorter than 15 seconds (like ringtones or WhatsApp voice notes) are filtered out automatically.
- **Notifications are not appearing:**
  Ensure notifications are enabled in both **Trubble Settings** and Android **App Info → Notifications**.
- **"App not installed" error during APK install:**
  Make sure you have at least 100 MB of free storage and that "Install Unknown Apps" is allowed. If installing a build signed with a different key, uninstall the older test build first.

---

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3
- **Media Engine:** AndroidX Media3 (`ExoPlayer`)
- **Networking & Async:** OkHttp, Retrofit, Kotlin Coroutines & Flow
- **Streaming & Metadata:** YouTube Music InnerTube API + NewPipeExtractor v0.26.5
- **Lyrics:** LRCLIB Synced Lyrics API
- **Sync & Persistence:** Firebase Realtime Database (with disk persistence), Jetpack DataStore
- **Graphics & Background Work:** Coil, AndroidX Palette API, AndroidX WorkManager

---

## Copyright, Trademarks & DMCA Disclaimer

### 1. Application Copyright
Copyright © 2026 **Trubble**. All original source code, UI layouts, custom branding, and the Trubble logo created for this project are owned by the project author and governed by the repository's [License](#license).

### 2. Third-Party Media & Content Disclaimer
- **No Hosted Content:** Trubble does **not** host, upload, store, cache on external servers, or distribute any copyrighted audio files, music tracks, album artwork, or lyrics.
- **Real-Time Public APIs:** All streamed audio, metadata, and lyrics are fetched directly on the user's device in real time from publicly accessible third-party services.
- **Educational & Personal Use:** This software is developed strictly for personal, non-commercial, and educational use. Users are responsible for complying with the Terms of Service of any third-party platforms and the applicable copyright laws in their region.

### 3. Trademarks Notice
- **YouTube** and **YouTube Music** are registered trademarks of Google LLC.
- **Android** and **Firebase** are trademarks of Google LLC.
- Trubble is an independent project and is **not** affiliated with, endorsed by, sponsored by, or officially connected to YouTube or Google LLC in any way. All third-party product names, logos, and brands remain the property of their respective owners.

### 4. DMCA & Takedown Policy
Because Trubble does not host or store any copyrighted media files on its own servers, copyright takedown requests for specific songs, videos, or lyrics should be directed to the original content host (such as YouTube or LRCLIB).
If you are a copyright holder and believe any asset, code, or branding hosted directly inside this GitHub repository infringes your rights, please open an issue or contact the maintainer at `YOUR_SUPPORT_EMAIL@example.com` with full details, and the material will be reviewed and removed promptly.

---

## License

This project is licensed under the **MIT License** — you are free to use, study, and modify the original codebase with proper attribution, subject to the license terms.

```text
MIT License

Copyright (c) 2026 Trubble

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
