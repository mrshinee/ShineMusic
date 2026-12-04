<div align="center">

<img src="https://capsule-render.vercel.app/api?type=waving&color=gradient&customColorList=12,20,24&height=230&section=header&text=ShineMusic&fontSize=72&fontColor=ffffff&animation=fadeIn&fontAlignY=36&desc=Your%20music.%20Your%20mood.%20Your%20shine.&descSize=20&descAlignY=58" alt="ShineMusic banner" width="100%"/>

<img src="assets/equalizer.svg" alt="animated equalizer" height="60"/>

<a href="https://git.io/typing-svg">
  <img src="https://readme-typing-svg.demolab.com?font=Fira+Code&weight=600&size=20&duration=3000&pause=900&color=A78BFA&center=true&vCenter=true&width=640&lines=A+Jetpack+Compose+music+player+%F0%9F%8E%A7;Art-coloured+full-screen+player+%F0%9F%8E%A8;Synced+lyrics%2C+queue+%26+sleep+timer+%F0%9F%8C%99;Background+playback+with+Media3+%F0%9F%94%94" alt="Typing animation"/>
</a>

<br/>

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material_3-6750A4?style=for-the-badge&logo=materialdesign&logoColor=white)
![Media3](https://img.shields.io/badge/Media3-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Spotify](https://img.shields.io/badge/Spotify_Metadata-1DB954?style=for-the-badge&logo=spotify&logoColor=white)

![JDK](https://img.shields.io/badge/JDK-17-orange?style=flat-square)
![SDK](https://img.shields.io/badge/Android_SDK-34-brightgreen?style=flat-square)
![Platform](https://img.shields.io/badge/platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)
![Status](https://img.shields.io/badge/status-active-a78bfa?style=flat-square)

</div>

---

## ✨ Overview

**ShineMusic** is a Jetpack Compose music player with an **M3-Play-inspired UI** (original code, not a copy). It blends a warm, expressive Home screen with a full-screen player that takes its colours from the album art.

| 🏠 Home | 🎧 Player | 🔍 Discover |
|:--|:--|:--|
| Time-based greeting card | Art-coloured full-screen UI | Spotify-powered search |
| Mood chips | Pill transport buttons | Mood-based browsing |
| 2×2 quick-access pills | Synced lyrics | "Fresh on Spotify" row |
| Expanding hero carousel | Queue + sleep timer | HD covers |

---

## 📸 Screenshots

<div align="center">

| Home | Player | Lyrics | Search |
|:-:|:-:|:-:|:-:|
| <img src="screenshots/home.png" width="180"/> | <img src="screenshots/player.png" width="180"/> | <img src="screenshots/lyrics.png" width="180"/> | <img src="screenshots/search.png" width="180"/> |

</div>

> 💡 Drop your screenshots into a `screenshots/` folder with the names above (or edit the paths).

---

## 🚀 Features

- 👋 **Time-based greeting card** that changes through the day
- 🎭 **Mood chips** for instant vibe-based playlists
- 🟦 **2×2 quick-access pills** and an **expanding hero carousel**
- 🫧 **Floating pill navigation**
- 🎨 **Art-coloured full-screen player** with pill transport buttons
- 📝 **Synced lyrics** via [lrclib.net](https://lrclib.net)
- 📜 **Queue management**
- 🌙 **Sleep timer**
- ❤️ **Favourites** and 🕘 **history**
- 🔔 **Background playback** with notification controls (Media3)
- 📊 **Animated equalizer** "now playing" indicator on cards, rows, hero button and mini player
- 🛡️ **Resilient networking**: retries, fallback servers, 10-minute cache, auto-skip on broken streams

---

## 🧰 Tech Stack

| Layer | Tech |
|:--|:--|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Playback | Media3 (ExoPlayer + MediaSession) |
| Lyrics | lrclib.net |
| Music source | JioSaavn-style API (audio) |
| Metadata | Spotify Web API (Client Credentials) |
| Build | Gradle, JDK 17, Android SDK 34 |

---

## ⚡ Getting Started

### Requirements
- JDK **17**
- Android SDK **34**
- Android Studio or AndroidIDE

### Build

```bash
git clone https://github.com/<your-username>/ShineMusic.git
cd ShineMusic
./gradlew assembleDebug
```

Or just open the project in Android Studio and press ▶️ **Run**.

### API base URL

Set it in `app/build.gradle`:

```groovy
API_BASE = "https://your-api-host"   // JioSaavn-style: /api/search/songs?query=
```

Backup servers can be listed in `API_FALLBACKS`.

---

## 🟢 Spotify Setup

Spotify provides **metadata, search and HD covers**. Audio is matched from Saavn.

Create `secrets.properties` in the project root (it is git-ignored):

```properties
SPOTIFY_CLIENT_ID=your_client_id
SPOTIFY_CLIENT_SECRET=your_client_secret
UPDATE_URL=https://raw.githubusercontent.com/<you>/<repo>/main/version.json
```

- Uses the **Client Credentials** flow (no user login).
- Powers the **Search** tab, **mood chips** and the **"Fresh on Spotify"** Home row.
- If Spotify is unavailable, the app falls back to Saavn alone.

---

## 🔐 Release Signing

`shinemusic.jks` + `keystore.properties` sign every release build.

> ⚠️ **Never lose them, and always reuse the same ones**, or users won't be able to update.

```bash
./gradlew assembleRelease
```

📦 Output: `app/build/outputs/apk/release/app-release.apk`

Or in Android Studio: **Build → Build APK(s)** (release variant).

---

## 🔄 In-App Updates

ShineMusic shows an **"Update available"** dialog on launch.

1. Host a `version.json` at a direct link (a GitHub raw link works) → see `version.json.example`
2. Put the link in `secrets.properties` as `UPDATE_URL=...` and build once
3. For every release:
   - Raise `versionCode` (+1) and `versionName` in `app/build.gradle`
   - Build and upload the new APK
   - Edit `version.json`

```json
{
  "versionCode": 2,
  "versionName": "1.1.0",
  "apkUrl": "https://github.com/<you>/<repo>/releases/download/v1.1.0/app-release.apk",
  "notes": "What's new in this version",
  "force": false
}
```

Setting `"force": true` makes the dialog impossible to dismiss.

---

## 📝 Changelog

<details open>
<summary><b>Latest</b></summary>

- 🧹 **Home top bar**: removed History / Search / Notification icons; "ShineMusic" is now single-line
- 📊 **Animated equalizer** ("now playing" logo) on song cards, list rows, hero button and the mini player
- 🌐 **API**:
  - Duplicate songs removed everywhere (by id and by title + artist)
  - Retry + fallback servers (`API_FALLBACKS`) and a 10-minute cache
  - Race fixes for chips and search
  - Auto-skip on broken streams
  - Tapping the current song no longer restarts it

</details>

---

## ⚖️ Disclaimer

ShineMusic is an independent project for learning and personal use. It is not affiliated with or endorsed by Spotify, JioSaavn or lrclib. All music, artwork and metadata belong to their respective owners. Make sure your use of any third-party API complies with its terms.

---

## 🤝 Contributing

Issues and pull requests are welcome. Fork the repo, create a feature branch, and open a PR. ⭐ A star is always appreciated!

## 📄 License

Add your license here (for example MIT) in a `LICENSE` file.

<div align="center">

<br/>

**Made with 💜 and Jetpack Compose**

<img src="https://capsule-render.vercel.app/api?type=waving&color=gradient&customColorList=12,20,24&height=120&section=footer" width="100%" alt="footer"/>

</div>
