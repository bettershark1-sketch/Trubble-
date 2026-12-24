<div align="center">

<img src="Trubble_logo_1024_square_no_corners.png" alt="Trubble" width="520">

### A sleek, fast and feature-packed Android music player

Endless discovery, smart autoplay, offline listening and a studio-grade audio engine, wrapped in a dark, animated, Material 3 interface.

[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-3DDC84?logo=android&logoColor=white)](#download--install)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)](#tech-stack)
[![Release](https://img.shields.io/github/v/release/bettershark1-sketch/Trubble-?color=34D399&label=Latest%20release)](../../releases/latest)
[![Downloads](https://img.shields.io/github/downloads/bettershark1-sketch/Trubble-/total?color=34D399&label=Downloads)](../../releases)
[![License](https://img.shields.io/badge/License-GPLv3-blue)](#license)

[**Download**](../../releases/latest) · [**Key Features**](#key-features) · [**Screenshots**](#screenshots) · [**Build**](#build-from-source) · [**FAQ**](#faq--troubleshooting)

</div>

---

## About

**Trubble** is a modern music player for Android built with Kotlin and Jetpack Compose. Open the app and the Home screen is already full of trending songs, fresh releases and mixes picked for you. Tap a song and it starts playing within about a second. When it ends, smart autoplay keeps the music going with songs that actually fit, not just the rest of your search results.

Everything is designed to feel smooth: fluid animations, a dark graphite theme with a green accent, a rich Now Playing screen, and full control from the notification and lock screen.

> **Name idea:** *Treble* + *Bubble*. The logo is a metallic **T** with a live sound-wave running through it.

---

## Key Features

### Discover
- **Endless Home feed** that never runs out. Scroll and new shelves keep loading (trending charts, new releases, moods and genres, quick picks, top artists).
- **Hero banner carousel** with Trending Now, Made for You and New Releases.
- **Moods and Genres** tiles to jump straight into Chill, Workout, Romance, Party, Focus and more.
- **Pull to refresh** to reload your mixes.
- **Powerful search** with live suggestions for songs, albums, artists and playlists.

### Playback
- **Fast start**: streams are resolved in parallel, cached and pre-loaded for the next tracks.
- **Smart autoplay**: after you play a song, Trubble builds a varied radio of similar songs, more from the same artist and a few discoveries from your taste, without repeating what you just heard.
- **Queue control**: Play next, Add to queue, reorder and remove.
- **Crossfade**, gapless-style transitions and a **sleep timer**.
- **Background playback** with a media notification, lock-screen controls and Bluetooth/headset buttons (Previous, Play/Pause, Next).

### Audio Lab
- **Equalizer** with custom presets and **bass boost**.
- **Loudness normalization** so every song plays at a similar volume.
- **Mono and spatial audio** options and a configurable signal path.
- **Streaming quality** selection for Wi-Fi and mobile data.

### Offline
- **Download songs** and play them with no internet.
- **Parallel chunked downloads** with live speed and progress, a background download queue and automatic resume.
- **Offline library** with the real size on your device.

### Your library
- **Likes and playlists**, plus recently played.
- **Listening summary** with your listening time and plays.
- **Local music** support for audio stored on your phone.

### Design
- **Dark graphite theme** with a green accent, large artwork and rounded cards.
- **Dynamic colors from album art** on the Now Playing screen.
- **Animations everywhere**: staggered list entrances, shared transitions, spring mini-player, animated equalizer, press feedback and haptics.
- Respects Android's *Remove animations* accessibility setting.

### Under the hood
- Parallel, self-healing **stream resolver** that automatically recovers from expired links.
- Smart caching (feed, search, stream URLs) for instant loading and low data use.
- Built-in **Stream Debug Log** to see exactly what happened when a song does not play.
- **No account and no ads.**

---

## Screenshots

| Home | Now Playing | Library |
|:---:|:---:|:---:|
| <img src="docs/screenshots/home.png" width="240"> | <img src="docs/screenshots/now-playing.png" width="240"> | <img src="docs/screenshots/library.png" width="240"> |

| Search | Audio Lab | Downloads |
|:---:|:---:|:---:|
| <img src="docs/screenshots/search.png" width="240"> | <img src="docs/screenshots/audio-lab.png" width="240"> | <img src="docs/screenshots/downloads.png" width="240"> |

> Add your screenshots to `docs/screenshots/` with the file names above.

---

## Download & Install

1. Go to the [**Releases**](../../releases/latest) page and download `Trubble.apk`.
2. Open the file on your phone. If Android asks, allow **Install unknown apps** for your browser or file manager.
3. Tap **Install** and open Trubble.

**Requirements:** Android 7.0 (API 24) or newer, an internet connection for streaming.

> **Updating or "App not installed"?** An old build signed with a different key must be uninstalled first (your settings will reset). Builds signed with the same key update in place.

---

## How it works

Trubble does not host or store any music. It reads public metadata and audio stream links from YouTube Music's web interface on your device, and plays them with Android's Media3 player.

```
 Search / Home feed ──▶ YouTube Music InnerTube API ──▶ tracks, albums, artists
                                      │
 Play a song ──▶ Stream resolver (several clients race in parallel + NewPipe Extractor fallback)
                                      │
                         first valid audio stream wins
                                      │
              Media3 ExoPlayer ──▶ audio effects (EQ, bass, loudness, spatial)
                                      │
                MediaSession ──▶ notification · lock screen · headset controls
```

### Tech stack

| Area | Technology |
|---|---|
| Language / UI | Kotlin, Jetpack Compose, Material 3 |
| Playback | AndroidX Media3 (ExoPlayer, MediaSession, HLS) |
| Networking | OkHttp, kotlinx.serialization, Jsoup |
| Stream extraction | YouTube Music InnerTube + [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) |
| Images | Coil |
| Concurrency | Kotlin Coroutines and Flow |
| Min / Target SDK | 24 / 36 |

---

## Build from source

**Prerequisites:** Android Studio (latest stable), JDK 17, Android SDK 36.

```bash
git clone https://github.com/bettershark1-sketch/Trubble-.git
cd Trubble-
./gradlew assembleDebug
```

The APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

**Release build with your own key:**

```bash
keytool -genkey -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000

KEYSTORE_PATH=/path/to/my-upload-key.jks \
STORE_PASSWORD=*** KEY_ALIAS=upload KEY_PASSWORD=*** \
./gradlew :app:assembleRelease
```

Never commit your keystore or passwords.

**Build without Android Studio:** push the repository to GitHub and run the **Build APK** workflow from the *Actions* tab. Your APK appears under *Artifacts*.

---

## FAQ / Troubleshooting

**A song does not play and I see "Sign in to confirm you're not a bot".**
YouTube sometimes blocks an IP address (common on cloud servers, VPNs and some shared networks). Switch between Wi-Fi and mobile data, turn off your VPN and try again. Open *Settings → Audio Sources & Providers → View Stream Debug Log* to see the exact reason.

**Songs take long to start.**
Use a faster connection, and keep the app updated. Trubble pre-loads upcoming tracks, so the first song may take a moment longer than the following ones.

**A download stays at 0% or fails.**
Check your free storage and connection, then use *Retry* on the item in Downloads. The failed item shows the reason.

**The notification buttons do nothing.**
Update to the latest release and make sure battery optimization is not restricting Trubble (*Settings → Apps → Trubble → Battery → Unrestricted*).

**Is Trubble on the Play Store?**
No. Trubble is distributed through GitHub Releases.

---

## Roadmap

- [x] Endless Home feed, banners and mixes
- [x] Smart autoplay
- [x] Offline downloads with a parallel downloader
- [x] Equalizer, bass boost and loudness normalization
- [ ] Synced lyrics screen
- [ ] Home-screen widgets
- [ ] Listening stats / yearly Wrapped with shareable cards
- [ ] Library backup and restore
- [ ] In-app update checker
- [ ] Android Auto support

Have an idea? [Open a feature request](../../issues/new).

---

## Disclaimer

Trubble is an **independent, unofficial** project. It is **not affiliated with, endorsed by or sponsored by YouTube, Google or any music label or artist.** All trademarks and content belong to their respective owners.

Trubble does not host, upload or distribute any music. Streams and metadata come from third-party sources and may stop working or change at any time. Using such services may be subject to their Terms of Service. You are responsible for how you use this app. Download songs only for **personal, offline listening** when you have the right to, and do not share or sell them. This project is provided for **educational and personal use**.

If you are a rights holder and have a concern, please [open an issue](../../issues).

---

## Contributing

Contributions are welcome.

1. Fork the repository and create a branch: `git checkout -b feature/my-feature`
2. Make your changes and make sure `./gradlew assembleDebug` passes.
3. Commit, push and open a Pull Request describing what you changed and why.

When reporting a bug, please include your Android version, device model, steps to reproduce, and the copied **Stream Debug Log** if the problem is about playback.

---

## License

Trubble is released under the **GNU General Public License v3.0**, because it uses GPL-licensed components (NewPipeExtractor). See [`LICENSE`](LICENSE) for the full text.

---

## Acknowledgements

- [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) by TeamNewPipe
- [AndroidX Media3](https://developer.android.com/media/media3) and Jetpack Compose by Google
- [OkHttp](https://square.github.io/okhttp/), [Coil](https://coil-kt.github.io/coil/), [Jsoup](https://jsoup.org/) and [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization)
- [LRCLib](https://lrclib.net) for synced lyrics data (when lyrics are enabled)

---

<div align="center">

**Made with ♥ by [NotLuvvix](https://github.com/bettershark1-sketch)**

If you like Trubble, give the repo a ⭐. It really helps!

</div>
