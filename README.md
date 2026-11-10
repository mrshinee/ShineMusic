<div align="center">

# 🎵 ShineMusic

**A modern, expressive music player built with Jetpack Compose & Material 3**

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Media3](https://img.shields.io/badge/Media3-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![JDK](https://img.shields.io/badge/JDK-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![SDK](https://img.shields.io/badge/Android%20SDK-34-34A853?style=for-the-badge&logo=android&logoColor=white)

*M3-Play-inspired UI · original code · not a copy*

[Features](#-features) · [Getting Started](#-getting-started) · [Spotify](#-spotify-integration) · [Release](#-release-signing) · [Updates](#-in-app-updates)

</div>

---

## ✨ Features

| | |
|---|---|
| 👋 **Smart Home** | Time-based greeting card, mood chips, 2×2 quick-access pills |
| 🎠 **Hero Carousel** | Expanding hero carousel with animated "now playing" button |
| 🧭 **Floating Navigation** | Pill-shaped floating nav bar |
| 🎨 **Adaptive Player** | Full-screen player that takes colours from the album art, with pill transport buttons |
| 📝 **Synced Lyrics** | Live lyrics via [lrclib.net](https://lrclib.net) |
| 📃 **Queue & Sleep Timer** | Manage what's next, fall asleep to music |
| ❤️ **Library** | Favourites and listening history |
| 🔔 **Background Playback** | Notification controls powered by Media3 |
| 🟢 **Spotify Metadata** | Search, mood chips, HD covers and the "Fresh on Spotify" row |
| 🚀 **In-app Updates** | "Update available" dialog with optional forced updates |

---

## 🆕 What's New

- 🧹 **Cleaner top bar** – removed History / Search / Notification icons; "ShineMusic" is now single-line.
- 📊 **Animated equalizer** – "now playing" logo on song cards, list rows, the hero button and the mini player.
- 🌐 **More reliable API**
  - Duplicate songs removed everywhere (by id and by title + artist)
  - Retry + fallback servers (`API_FALLBACKS`) and a 10-minute cache
  - Race-condition fixes for chips and search
  - Auto-skip on broken streams
  - Tapping the current song no longer restarts it

---

## 🚀 Getting Started

**Requirements**

- ☕ JDK 17
- 🤖 Android SDK 34
- Android Studio or AndroidIDE

**Build**

```bash
./gradlew assembleDebug
```

Or just open the project in Android Studio / AndroidIDE and hit **Run**.

**API**

The base URL lives in `app/build.gradle` as `API_BASE` (JioSaavn-style endpoint: `/api/search/songs?query=`).

---

## 🟢 Spotify Integration

Spotify provides **metadata, search and HD covers**; the actual audio is matched from Saavn.

1. Create `secrets.properties` in the project root (it's git-ignored):

   ```properties
   SPOTIFY_CLIENT_ID=your_client_id
   SPOTIFY_CLIENT_SECRET=your_client_secret
   ```

2. Build and run. That's it. It uses the Client-Credentials flow, so no user login is needed.

**Used for:** Search tab · mood chips · "Fresh on Spotify" Home row.
If Spotify is unavailable, the app gracefully falls back to Saavn alone.

---

## 🔐 Release Signing

> [!WARNING]
> `shinemusic.jks` and `keystore.properties` sign every release build.
> **Never lose them. Always reuse the same ones.**

**Build**

- Android Studio → *Build → Build APK(s)* (release variant), or
- ```bash
  ./gradlew assembleRelease
  ```

**Output**

```
app/build/outputs/apk/release/app-release.apk
```

---

## 🔄 In-app Updates

ShineMusic shows an **Update available** dialog on launch when a newer version exists.

**One-time setup**

1. Host a `version.json` at a direct link (a GitHub raw link works fine). See `version.json.example`.
2. Add the link to `secrets.properties`:

   ```properties
   UPDATE_URL=https://raw.githubusercontent.com/<user>/<repo>/main/version.json
   ```

3. Build once.

**For every new release**

| Step | Action |
|:---:|---|
| 1 | Raise `versionCode` (+1) and `versionName` in `app/build.gradle` |
| 2 | Build the release APK |
| 3 | Upload the new APK |
| 4 | Edit `version.json` → new `versionCode`, `apkUrl`, `notes` |

Users get the dialog on their next app launch.

> [!TIP]
> Set `"force": true` in `version.json` to make the dialog impossible to dismiss.

---

<div align="center">

Made with ❤️ and Jetpack Compose

</div>
