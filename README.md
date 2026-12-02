# Minab Video Compressor

**HandBrake-Grade Video Compression on Android** — combining **`FFmpeg + libx264 / libx265 / AV1`** constant-quality (CRF) precision with **Jetpack Media3 Hardware (`MediaCodec`)** acceleration inside a calm, editorial **Film Lab** interface.

![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024--36)-3DDC84?style=flat-square&logo=android&logoColor=white)
![License](https://img.shields.io/badge/License-GPL--3.0-D94E28?style=flat-square)
![Version](https://img.shields.io/badge/Release-v0.1.1-1F7A54?style=flat-square)
![16KB Pages](https://img.shields.io/badge/16KB%20Page%20Size-Compliant-22C55E?style=flat-square)

---

## Highlights | ویژگی‌های کلیدی

* **Hybrid Dual-Engine Architecture (معماری هیبریدی دو موتوره):**
  * **HandBrake Quality Mode (`libx264` Default):** Exact Constant Rate Factor (`CRF`), HandBrake-style presets, auto black-bar `cropdetect`, VFR preservation, `MP4 / MOV / MKV` container output, and `MP4 +faststart`.
  * **Fast Hardware Mode (`Jetpack Media3 Transformer`):** 5–10× faster compression with minimal battery & heat using dedicated MediaCodec silicon (with automatic seamless fallback to `x264`).
* **Calm Editorial "Film Lab" UI (رابط کاربری آرام، دقیق و بدون شلوغی):**
  * Focused 4-step workflow: Pick a video → choose **Small / Balanced / High Quality** (with **Advanced** collapsed until needed) → watch live kinetic aperture progress → compare with an interactive **Before / After Split Slider**.
  * Warm Paper Light, Carbon Dark, AMOLED, and System Auto themes with restrained single-accent palettes (**Terracotta**, **Cobalt**, **Sage**, **Material You**), reduced-motion support, and live **Persian (Vazirmatn RTL) / English (LTR)** switching.
* **Persistent Bug Log & Diagnostics:**
  * Built-in persistent **Bug Log** recording FFmpeg/Media3 errors, warnings, fallbacks, and uncaught crashes with one-tap download as `.txt` to `Downloads/MinabVideoCompressor/`.
* **Practical Mobile Utilities:**
  * **5-Second Real Preview Test**, **Filmstrip Trim Timeline**, **Target File Size (MB)**, **Multi-Video Batch Queue**, **Foreground Service** progress, and **Android Thermal API** CPU throttling guard.

---

## Download | دانلود نسخه قابل نصب (`v0.1.1`)

Visit **[GitHub Releases](../../releases/tag/v0.1.1)** and install the APK matching your device (upgrades seamlessly over `v0.0.1` and `v0.1.0`):
* **`MinabVideoCompressor-v0.1.1-arm64-v8a.apk`** — **Recommended** for 64-bit Android 7.0+ phones.
* **`MinabVideoCompressor-v0.1.1-universal.apk`** — Includes both `arm64-v8a` and `x86_64` binaries.

---

## Cloud Build & Release (GitHub Actions)

All official builds and signed APKs are compiled **100% in the cloud** via [.github/workflows/build-and-release.yml](.github/workflows/build-and-release.yml):
- Every push/PR to `main` runs `./gradlew testDebugUnitTest` and verifies `./gradlew assembleRelease`.
- Pushing a version tag (`v*`) compiles, signs with the persistent repository keystore secrets, and publishes APKs to GitHub Releases.

---

## License & Credits

Licensed under the **GNU General Public License v3.0** ([LICENSE](LICENSE)).

* Inspired by [HandBrake](https://github.com/HandBrake/HandBrake).
* Powered by [FFmpegKit Maintained](https://github.com/ffmpegkit-maintained/ffmpeg) (`ffmpeg-kit-full-gpl`), [AndroidX Media3](https://developer.android.com/media/media3), and [Vazirmatn](https://github.com/rastikerdar/vazirmatn) typography.
