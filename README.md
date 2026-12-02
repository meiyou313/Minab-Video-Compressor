# PocketBrake

**HandBrake-Grade Video Compression on Android** — combining **`FFmpeg + libx264 / libx265 / AV1`** constant-quality (CRF) precision with **Jetpack Media3 Hardware (`MediaCodec`)** acceleration inside a modern **Material 3 Expressive** Compose studio.

![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024--36)-3DDC84?style=flat-square&logo=android&logoColor=white)
![License](https://img.shields.io/badge/License-GPL--3.0-8B5CF6?style=flat-square)
![Version](https://img.shields.io/badge/Release-v0.1.0-06B6D4?style=flat-square)
![16KB Pages](https://img.shields.io/badge/16KB%20Page%20Size-Compliant-10B981?style=flat-square)

---

## Highlights | ویژگی‌های کلیدی

* **Hybrid Dual-Engine Architecture (معماری هیبریدی دو موتوره):**
  * 🎯 **HandBrake Quality Mode (`libx264` Default):** Exact Constant Rate Factor (`CRF`), HandBrake-style presets (`Fast 1080p` philosophy), auto black-bar `cropdetect`, VFR preservation, and `MP4 +faststart` for instant social/web playback.
  * ⚡ **Fast Hardware Mode (`Jetpack Media3 Transformer`):** 5–10× faster compression with ultra-low battery & heat using your phone's dedicated MediaCodec silicon (with automatic seamless fallback to `x264` if a stream is unsupported).
* **H.264 by Default (پیش‌فرض روی H.264):** 100% compatible with Telegram, WhatsApp, Instagram, older phones, and smart TVs — while `H.265 (HEVC)` and `AV1` are one tap away in Advanced Settings.
* **Flagship Animated Material 3 Expressive UI (رابط کاربری مدرن و چشم‌نواز):**
  * Animated breathing Aurora Mesh background, liquid sine-wave progress ring, spring-physics engine toggle, celebration particle burst, and **4 curated palettes** (*Aurora*, *Sunset Cinema*, *Cyber Emerald*, *Material You*) + Dark / Light / AMOLED modes.
  * Full **Bilingual RTL/LTR** support (**فارسی با فونت وزیرمتن** + **English**) switchable live inside the app.
* **Real-World Mobile Utilities:**
  * **5-Second Real Preview Test** with embedded Media3 ExoPlayer before starting long encodes.
  * **Live Before / After Instant Playback Toggle** on the Result screen + safe Trash/Delete of original file.
  * **Target File Size Mode** (e.g., shrink under `25 MB`), **Video Trim**, **Multi-Video Batch Queue**, **Foreground Service** notification progress, and **Android Thermal API** CPU throttling guard.

---

## Engine Comparison | مقایسه موتورها

| Feature | HandBrake Quality (Default) | Fast Hardware (`MediaCodec`) |
| :--- | :--- | :--- |
| **Backend** | FFmpeg (`libx264` / `libx265` / `AV1`) | Jetpack Media3 `Transformer` |
| **Quality / Size Ratio** | **Best (Desktop HandBrake parity)** | Good (~15–25% larger at equal quality) |
| **Speed on ARM64** | Medium | **Blazing Fast (5–10×)** |
| **Battery & Heat** | Moderate–High (Thermal guarded) | **Minimal** |

---

## Download | دانلود نسخه قابل نصب (`v0.1.0`)

Visit **[GitHub Releases](../../releases/tag/v0.1.0)** and install the APK matching your device:
* **`Minab-Video-Compressor-v0.1.0-arm64-v8a.apk`** (~51 MB) — **Recommended** for 64-bit Android 7.0+ phones (includes full `libffmpegkit` + `libx264`/`libx265` engine).
* **`Minab-Video-Compressor-v0.1.0-universal.apk`** (~93 MB) — Includes both `arm64-v8a` and `x86_64` binaries (phones, tablets, Chromebooks, emulators).

### What's new in v0.1.0 — complete UI/UX redesign ("Studio")
* **Four real colour palettes** (Aurora, Sunset Cinema, Cyber Emerald, Material You) with gradient buttons, cards and progress ring, plus **System / Dark / Light / AMOLED** appearance modes.
* **Dedicated Settings screen**: Appearance, Language (Persian RTL / English LTR), Logs & Diagnostics (real in-app event log, copy/clear, diagnostic info) and General (About, version, clear history).
* **Redesigned Home / Studio / Processing / Result screens** with a gradient hero, savings cards, stat tiles and spring animations. The encoding core (FFmpeg / Media3) is unchanged.

> **Note:** 16 KB page-size compliant `FFmpegKit 8.1.9` ships 64-bit (`arm64-v8a`, `x86_64`) native binaries.

---

## Build from Source

Requirements: **JDK 17**, **Android SDK (Compile SDK 36, Min SDK 24)**.

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

> **CI Note:** A ready-to-use GitHub Actions build and release workflow template is included at `docs/ci/build-and-release.yml` (move it to `.github/workflows/` if your GitHub token includes the `workflow` scope).

---

## License & Credits

Licensed under the **GNU General Public License v3.0** ([LICENSE](LICENSE)).

* Inspired by the encoding philosophy and preset design of [HandBrake](https://github.com/HandBrake/HandBrake).
* Powered by [FFmpegKit Maintained](https://github.com/ffmpegkit-maintained/ffmpeg) (`ffmpeg-kit-full-gpl`), [AndroidX Media3](https://developer.android.com/media/media3), and [Vazirmatn](https://github.com/rastikerdar/vazirmatn) typography.
