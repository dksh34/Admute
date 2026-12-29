<div align="center">

<img src="docs/images/app-icon.png" alt="AdMute App Icon" width="112" height="112" />

# AdMute

**Automatic Ad Muter, Video Ad Skipper & SponsorBlock Guard for Android**

*Silence audio ads on **Spotify** & **YouTube Music**, auto-tap **Skip** on **YouTube**, and jump straight past in-video **sponsor reads** — all cleanly on-device.*

<p>
  <a href="releases/AdMute-v1.0.0-debug.apk">
    <img src="https://img.shields.io/badge/Download-APK%20v1.0.0-1CE882?style=for-the-badge&logo=android&logoColor=052414" alt="Download AdMute APK" />
  </a>
  <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024–37)-151A18?style=for-the-badge&logo=android&logoColor=1CE882" alt="Android API 24-37" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-151A18?style=for-the-badge&logo=kotlin&logoColor=C084FC" alt="Kotlin & Jetpack Compose" />
  <img src="https://img.shields.io/badge/Material%203-Obsidian%20Studio-151A18?style=for-the-badge" alt="Material 3" />
  <img src="https://img.shields.io/badge/SponsorBlock-SHA--256%20Privacy-FF9F43?style=for-the-badge" alt="SponsorBlock Privacy" />
</p>

<p>
  <a href="#-download">Download APK</a> •
  <a href="#-visual-demo">Visual Demo</a> •
  <a href="#-features">Features</a> •
  <a href="#-how-it-works">How It Works</a> •
  <a href="#-setup-guide">Setup Guide</a> •
  <a href="#-privacy--permissions">Privacy</a> •
  <a href="#-build-from-source">Build</a>
</p>

<br />

<img src="docs/images/hero-banner.jpg" alt="AdMute Obsidian Studio Hero Banner" width="100%" />

</div>

---

## 📦 Download

Grab the clean, pre-compiled Android APK directly from the repository:

| Artifact | Version | Size | Min Android | SHA-256 Checksum |
| :--- | :---: | :---: | :---: | :--- |
| [**`releases/AdMute-v1.0.0-debug.apk`**](releases/AdMute-v1.0.0-debug.apk) | `v1.0.0` | `22 MB` | Android 7.0 (API 24) | `46f5afd73a58f5b4e035191b76b8fa47b058467820be534e8ccbe674f8cc68e0` |

**Quick install via ADB:**
```bash
adb install -r releases/AdMute-v1.0.0-debug.apk
```

**Verify integrity (optional):**
```bash
sha256sum releases/AdMute-v1.0.0-debug.apk
```

> **Note:** This repository ships a debug-signed APK (`com.aistudio.mutebeat.vkqrzm`) so anyone can install and test immediately without needing a custom keystore. You can also build your own signed APK from source in seconds.

---

## 🎬 Visual Demo

### Interface Showcase
<p align="center">
  <img src="docs/images/app-screens-demo.svg" alt="AdMute Four-Screen Interface Showcase" width="100%" />
</p>

### Real-Time Ad Protection Pipeline
<p align="center">
  <img src="docs/images/demo-workflow.svg" alt="AdMute Real-Time Protection Workflow" width="100%" />
</p>

### YouTube SponsorBlock Timeline Skip
<p align="center">
  <img src="docs/images/sponsorblock-timeline.svg" alt="SponsorBlock Proportional Timeline Demo" width="100%" />
</p>

---

## ⚡ Features

### Platform Coverage Matrix

| Capability | Spotify | YouTube | YouTube Music |
| :--- | :---: | :---: | :---: |
| **Auto-mute during ads** | ✅ | ✅ | ✅ |
| **Auto-restore exact volume** | ✅ | ✅ | ✅ |
| **Auto-tap on-screen "Skip" button** | — | ✅ *(Accessibility)* | ✅ *(Accessibility)* |
| **Media next-track skip attempt** | ✅ *(fallback mute)* | — | ✅ |
| **SponsorBlock segment skipping** | — | ✅ *(Share / URL)* | ✅ *(Share / URL)* |
| **Device Broadcast Status listener** | ✅ *(fastest)* | — | — |
| **Custom keyword detection rules** | ✅ | ✅ | ✅ |
| **Per-app quick enable/disable chip** | ✅ | ✅ | ✅ |
| **Local Room history log** | ✅ | ✅ | ✅ |

### Highlights

- **🛡️ Dual Mute Engine** — Choose between **Stream Mute** (silences `STREAM_MUSIC` cleanly without moving your volume slider) or **Zero Volume** (saves your exact level, drops to `0`, and ramps smoothly back up with **Fade-In Restore**).
- **⏱️ Smart Safety Controls** — Configurable **Unmute Tail Delay** (`0–2500 ms`) to hide the last millisecond of an ad, plus a **Safety Auto-Unmute Timeout** (`30–180 s`) so your phone can never get stuck muted if an app closes mid-ad.
- **⏭️ YouTube Video Ad Skipper** — On-device `AccessibilityService` scoped *strictly* to `com.google.android.youtube` and `com.google.android.apps.youtube.music`. Spots **Sponsored** labels, ad countdown badges (`ad_progress_text`), and auto-taps **Skip** (`skip_ad_button`, `modern_skip_ad_text`, plus multilingual labels) as soon as it becomes clickable.
- **⏩ SponsorBlock Integration** — Uses SponsorBlock's official **privacy-preserving SHA-256 4-character hash-prefix API** (`sponsor.ajay.app`). Share any video from YouTube (**Share → AdMute**) or paste a URL / 11-char ID to load segments onto an interactive proportional timeline bar. Supports **8 categories**: `Sponsor`, `Self-Promo`, `Interaction`, `Intro`, `Outro`, `Preview`, `Filler`, and `Non-Music`, with **Auto-Skip** (240 ms anti-blip mute + `seekTo`) or **Auto-Mute** modes.
- **🧪 Custom Rules & Live Tester** — Ships with **10+ multilingual built-in signatures** (*Advertisement*, *Sponsored*, *Ad Break*, *Anuncio*, *Werbung*, *Publicité*, *Pubblicità*, etc.), optional **Strict Short-Clip Detection** (`≤ 35 s` with missing artist/album), user-defined rules by `Title`, `Artist`, or `Any Field`, and an interactive **Live Rule Tester** right inside the Rules tab.
- **📊 Local-Only History & Insights** — Tracks every muted ad, tapped Skip button, and skipped SponsorBlock segment in a local **Room** database with search, app filters (`All`, `Spotify`, `YouTube`, `Skip Sent`), total quiet time, average ad length, and one-tap **Add to Rules**.
- **🎨 Obsidian Studio Design** — Crafted with **Jetpack Compose**, **Material 3**, bundled local **Google Fonts** (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`), animated pulsing shield orb, live waveform indicator, `NavigationBar` / `NavigationRail` adaptive layout, and Dark / Light / System themes.

---

## 🧠 How It Works

```mermaid
flowchart LR
    subgraph Sources ["Media & UI Sources"]
        S[Spotify\nMediaSession + Broadcast]
        Y[YouTube & YT Music\nAccessibility + MediaSession]
        SB[YouTube Share / URL\nSponsorBlock API]
    end

    subgraph Engine ["AdMute On-Device Engine"]
        AD["AdDetector\n(Rules + Heuristics + View IDs)"]
        SMC["SponsorSegmentMatcher\n(SHA-256 Prefix + Position Tick)"]
        MC["MuteBeatCoordinator\n(State Machine & Safety Timeout)"]
    end

    subgraph Actions ["System Actions & Storage"]
        AM["AudioMuteController\n(Mute / Zero Vol / Fade / seekTo)"]
        AC["Accessibility ACTION_CLICK\n(Auto-Tap Skip Button)"]
        DB["Room DB + DataStore\n(Local History & Prefs)"]
    end

    S --> AD
    Y --> AD
    Y --> AC
    SB --> SMC
    AD --> MC
    SMC --> MC
    MC --> AM
    MC --> DB
```

### Project Structure

```text
AdMute/
├── releases/
│   └── AdMute-v1.0.0-debug.apk            # Ready-to-install debug APK (22 MB)
├── docs/images/
│   ├── app-icon.png                       # Rounded app icon
│   ├── hero-banner.jpg                    # Obsidian Studio hero artwork
│   ├── app-screens-demo.svg               # 4-screen UI demo showcase
│   ├── demo-workflow.svg                  # Real-time protection pipeline
│   ├── sponsorblock-timeline.svg          # SponsorBlock skip jump diagram
│   ├── wave-banner.jpg                    # In-app hero texture
│   └── quiet-shield.jpg                   # Empty-state illustration
└── app/src/main/
    ├── AndroidManifest.xml                # Scoped <queries>, services & SEND filter
    ├── res/xml/
    │   └── youtube_accessibility_service.xml
    └── java/com/example/
        ├── MuteBeatApp.kt                 # Manual AppContainer DI graph
        ├── MainActivity.kt                # Edge-to-edge host + ACTION_SEND handler
        ├── data/
        │   ├── Models.kt                  # Domain & EngineSnapshot state models
        │   ├── SponsorModels.kt           # SponsorBlock categories & segments
        │   ├── Entities.kt                # Room entities (ad_events, detection_rules)
        │   ├── MuteBeatDao.kt             # Reactive Flow DAOs
        │   ├── MuteBeatDatabase.kt        # Room DB (v2)
        │   ├── MuteBeatRepository.kt      # Repository + built-in signature seeding
        │   └── PreferencesRepository.kt   # DataStore Preferences
        ├── engine/
        │   ├── AdDetector.kt              # Pure Spotify/YouTube heuristic engine
        │   ├── AudioMuteController.kt     # STREAM_MUSIC mute, fade-in, skip & seekTo
        │   ├── MuteBeatCoordinator.kt     # Process-wide reactive engine coordinator
        │   ├── SpotifyAdListenerService.kt# NotificationListener + MediaSessionManager
        │   ├── SpotifyBroadcastReceiver.kt# Device Broadcast Status receiver
        │   ├── YouTubeAdAccessibilityService.kt # Scoped YouTube ad overlay skipper
        │   ├── SponsorBlockClient.kt      # SHA-256 hash-prefix HTTP client
        │   ├── SponsorSegmentMatcher.kt   # Active segment & cooldown matcher
        │   ├── YouTubeUrlParser.kt        # watch/youtu.be/shorts/embed/live parser
        │   ├── PermissionHelper.kt        # Access checks & Settings intents
        │   └── MuteActionReceiver.kt      # Silent notification "Unmute now" action
        └── ui/
            ├── MuteBeatRoot.kt            # Adaptive NavigationBar / NavigationRail
            ├── MuteBeatViewModel.kt       # MVVM state aggregation
            ├── theme/                     # Color, Type & Theme (Space Grotesk + JetBrains Mono)
            ├── components/                # AnimatedShieldOrb, Waveform, Pills, Metrics
            └── screens/
                ├── HomeScreen.kt          # Shield dashboard & Live Session Monitor
                ├── SponsorsScreen.kt      # SponsorBlock loader, timeline & categories
                ├── HistoryScreen.kt       # Searchable local ad & sponsor event log
                ├── RulesScreen.kt         # Built-in/custom rules & Live Rule Tester
                └── SettingsScreen.kt      # Mute engine, delays, permissions & theme
```

---

## 🚀 Setup Guide

1. **Install the APK** — Download [`releases/AdMute-v1.0.0-debug.apk`](releases/AdMute-v1.0.0-debug.apk) and install it on your Android 7.0+ device.
2. **Grant Notification Access** *(Spotify, YouTube Music & SponsorBlock playback sync)* — Open **AdMute** → tap **Notifications** (or **Settings → Permissions → Notification Access**) → enable **AdMute Media Monitor**.
3. **Grant Accessibility Access** *(YouTube video ad muting & auto-Skip)* — Tap **Enable YouTube Skip** on the Shield screen → enable **AdMute YouTube Ad Skipper** in Android Accessibility Settings.
4. **Boost Spotify Speed (Optional)** — In Spotify, go to **Settings → Privacy & Social** (or **Devices**) → enable **Device Broadcast Status**.
5. **Skip YouTube Sponsors** — While watching a YouTube video, tap **Share → AdMute** (or paste the link inside the **Sponsors** tab). AdMute fetches SponsorBlock segments privately and skips them automatically while the video plays.
6. **Test Your Audio Setup** — Open **Settings → Test Mute (2s)** to confirm media muting and volume restoration work smoothly on your device.

---

## 🔒 Privacy & Permissions

AdMute is designed for minimal permissions and zero telemetry. There are no accounts, no analytics SDKs, and no cloud databases.

| Permission / Access | Required For | What AdMute Does |
| :--- | :--- | :--- |
| **`NotificationListenerService`** | Spotify, YT Music, SponsorBlock position | Reads media session metadata (`title`, `artist`, `duration`, `position`) strictly for supported apps. |
| **`AccessibilityService`** | YouTube & YT Music video ads | Scoped in XML *only* to `com.google.android.youtube` and `com.google.android.apps.youtube.music`. Reads ad badges and taps **Skip**. Nothing leaves your device. |
| **`INTERNET`** | SponsorBlock API *(optional)* | Sends *only* the first **4 hex characters of `SHA-256(videoId)`** to `https://sponsor.ajay.app` when you load a video. |
| **`MODIFY_AUDIO_SETTINGS`** | Audio muting | Mutes/unmutes `STREAM_MUSIC` and restores your saved volume. |
| **`POST_NOTIFICATIONS`** | Optional alert | Shows a silent status alert with a one-tap **Unmute now** button while an ad is muted (Android 13+). |
| **Package `<queries>`** | App detection | Queries *only* `com.spotify.music`, `com.spotify.lite`, `com.google.android.youtube`, and `com.google.android.apps.youtube.music`. **Never** uses `QUERY_ALL_PACKAGES` or `SYSTEM_ALERT_WINDOW`. |

---

## 🛠️ Build from Source

### Prerequisites
- **Android Studio** (Meerkat / Narwhal or newer)
- **JDK 11+**
- **Android SDK 37**

### Build Commands
```bash
# Clone the repository
git clone <your-repo-url>
cd AdMute

# Build the debug APK
./gradlew assembleDebug

# Output: app/build/outputs/apk/debug/app-debug.apk
```

### Run Unit & Robolectric Tests
```bash
# Run all detection & SponsorBlock tests
./gradlew :app:testDebugUnitTest --tests "com.example.AdDetectorTest" --tests "com.example.SponsorBlockTest"
```

Included test coverage (`13 tests passing`):
- `AdDetectorTest`: Built-in ad signatures, brand placeholder detection, clean track allowance, custom user rules, strict short-clip heuristic, YouTube `skip_ad_button` resource IDs, pre-countdown Sponsored badges, false-positive guard against unrelated `"Skip"` dialogs, and source app mapping.
- `SponsorBlockTest`: YouTube URL/Shorts/Embed/YT Music ID parsing, 4-char lowercase SHA-256 hash prefix generation, matching `videoID` JSON parsing & sorting, and segment matcher category/duration/cooldown logic.

---

## ❓ FAQ & Known Limitations

<details>
<summary><strong>Does it need to be notification-based?</strong></summary>

For **Spotify** and **YouTube Music** audio ads, **yes** — Android sandboxes apps so `NotificationListenerService` is the standard permission required to access `MediaSessionManager` playback metadata and track positions without modifying those apps. For **YouTube in-video ads**, AdMute uses **Accessibility Access** instead to spot the on-screen ad overlay and tap **Skip**.
</details>

<details>
<summary><strong>Why doesn't Spotify always skip when an ad plays?</strong></summary>

Spotify Free ignores remote `skipToNext()` media commands during many server-side audio ads. Whenever that happens, AdMute automatically keeps media audio muted until the next song starts, then restores your exact previous volume.
</details>

<details>
<summary><strong>Why does SponsorBlock need Share → AdMute or a pasted link?</strong></summary>

The official YouTube Android app does not expose the raw 11-character `videoId` through `MediaSession` metadata or standard player Accessibility nodes. Sharing a video to AdMute (**Share → AdMute**) passes the exact link instantaneously with zero extra permissions, after which AdMute tracks live playback position via `MediaSession` and auto-seeks past every enabled segment.
</details>

<details>
<summary><strong>What if my phone kills AdMute in the background?</strong></summary>

Open **AdMute → Settings → Battery Optimization** and set AdMute to *Unrestricted* on OEM skins (Samsung, Xiaomi, OnePlus, etc.) that aggressively pause background listeners.
</details>

---

## 📸 Empty State & Theme Aesthetic

<p align="center">
  <img src="docs/images/quiet-shield.jpg" alt="AdMute Quiet History Illustration" width="260" />
</p>

Built around a calm, high-contrast **Obsidian Studio** aesthetic (`#0E1110` canvas, `#1CE882` signal mint when protected, `#FF9F43` mute amber when silencing an ad) with full **Dark / Light / System** theme support and accessible `48dp` minimum touch targets throughout.

---

## ⚠️ Disclaimer

AdMute is an independent utility project and is **not affiliated with, endorsed by, or sponsored by** Spotify AB, Google LLC, YouTube, or SponsorBlock. All trademarks belong to their respective owners.
