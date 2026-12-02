# Minab Video Compressor — Film Lab Design System (`v0.1.1`)

## 1. Visual Language & Rationale
- **Direction:** Calm, tactile **Editorial Film Lab** — warm neutral surfaces, hairline `1dp` borders, zero neon gradients, zero glassmorphism, and one disciplined accent color per theme.
- **Core User Flow (One Primary Action per Screen):**
  1. **Pick** a video (`HomeScreen` → `BreathingDropZone`)
  2. **Choose Preset** (`Small` / `Balanced` / `High Quality`) with `Advanced` collapsed (`StudioScreen`)
  3. **Compress** with live kinetic aperture feedback (`ProcessingScreen`)
  4. **Inspect & Share** with count-up savings & interactive **Before / After Split Slider** (`ResultScreen`)

## 2. Color Tokens (`ui/theme/Theme.kt`)
- **Warm Paper Light:** `canvas = #F6F4EF`, `surface = #FFFFFF`, `surfaceSubtle = #EDEAE3`, `border = #DFD9CE`, `borderStrong = #C8C0B2`, `ink = #171513`, `inkSecondary = #615C54`, `inkMuted = #8F897F`
- **Carbon Dark:** `canvas = #121110`, `surface = #1A1917`, `surfaceSubtle = #242220`, `border = #2E2B27`, `borderStrong = #45403A`, `ink = #F3F0EA`, `inkSecondary = #A39D93`, `inkMuted = #736D65`
- **AMOLED:** `canvas = #000000`, `surface = #11100F`, `surfaceSubtle = #1C1A18`, `border = #272421`, `borderStrong = #3B3732`
- **Single-Accent Palettes:**
  - `TERRACOTTA` (Default): `#D94E28` (Light) / `#E85D35` (Dark)
  - `COBALT`: `#2563EB` (Light) / `#4F8BFF` (Dark)
  - `SAGE`: `#1F7A54` (Light) / `#34A874` (Dark)
  - `DYNAMIC`: Android 12+ Material You primary
- **Semantic:** `success = #1F7A54 / #38B27A`, `warning = #B86B14 / #E09132`, `danger = #C6362C / #E8544A`

## 3. Typography, Spacing & Radii (`Type.kt`, `Theme.kt`)
- **Typefaces:** `Vazirmatn` (Persian RTL + Latin LTR) paired with tabular `FontFamily.Monospace` (`MinabMono`) with `fontFeatureSettings = "tnum"` for non-jittering file sizes, percentages, bitrates, and timers.
- **Spacing (`MinabSpace`):** `Xs = 4dp`, `Sm = 8dp`, `Md = 12dp`, `Lg = 16dp`, `Xl = 24dp`.
- **Radii (`MinabRadius`):** `Micro = 4dp`, `Control = 8dp`, `Card = 12dp`, `Media = 14dp`.

## 4. Motion Tokens (`ui/theme/Motion.kt`)
- **Durations:** `FAST = 120ms`, `MEDIUM = 200ms`, `STANDARD = 320ms`, `SLOW = 500ms`.
- **Easing:** `EaseOutExpo = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)`, `EaseInOut = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)`.
- **Springs:** `SpringSnappy (0.85f, Medium)`, `SpringSettle (0.78f, Low)`, `SpringGentle (0.92f, VeryLow)`.
- **Accessibility:** `rememberReducedMotion()` checks Android `ANIMATOR_DURATION_SCALE == 0f` to disable decorative loops, entrance offsets, and error shakes when reduced motion is enabled.

## 5. Animation Triggers & Tuning Guide
| Component | Trigger | Implementation | How to Tweak |
| :--- | :--- | :--- | :--- |
| **App Launch** | Composition enter (`HomeScreen`) | `Modifier.staggeredEntrance(index)` (`55ms` stagger, `26px` `translationY`, `alpha`) | Adjust `55L` delay or `MinabMotion.STANDARD` in `Motion.kt` |
| **Drop Zone** | Idle + Press | `BreathingDropZone` scales aperture `1f..1.038f` over `3200ms`; press scales `0.985f` (`SpringSnappy`) | Change `3200` / `1.038f` in `ExpressiveComponents.kt` |
| **Probing → Studio Card** | `isProbing` becomes `false` | `AnimatedContent` crossfades `EditorialSkeletonBlock` into loaded card (`320ms EaseOutExpo`) | Edit `studio_probe_morph` in `StudioScreen.kt` |
| **Preset / Segment Control** | Option tap | `EditorialSegmentedControl` animates thumb `offset` via `SpringSettleDp` (RTL-aware) | Adjust `SpringSettleDp` in `Motion.kt` |
| **Advanced Drawer** | Header tap | `EditorialCard` uses `animateContentSize(320ms EaseOutExpo)` + content fade | Adjust `advExpanded` animation in `StudioScreen.kt` |
| **Compression Progress** | `CompressionProgress` updates | `CompressionApertureCanvas` draws gauge ticks, smooth arc (`200ms`), rotating dashed ring, `AnimatedRollingText`, eased ETA | Adjust tick count / rotation period (`14000ms`) in `ExpressiveComponents.kt` |
| **Completion Count-Up** | `ResultScreen` enter | `CheckmarkDrawIcon` (`420ms` path draw) + `Animatable(0f..1f)` over `500ms EaseOutExpo` driving `-XX%`, saved MB & bar | Adjust `MinabMotion.SLOW` in `ResultScreen.kt` |
| **Before / After Split** | Horizontal drag | `BeforeAfterSplitSlider` updates `splitFraction` and clips top frame via `drawWithContent { clipRect }` | Adjust `0.06f..0.94f` clamp in `ExpressiveComponents.kt` |
| **Error Shake** | `CompressionState.FAILED` | `ErrorShakeContainer` animates `translationX` through damped offsets on error key change | Edit `offsets` list in `ExpressiveComponents.kt` |
