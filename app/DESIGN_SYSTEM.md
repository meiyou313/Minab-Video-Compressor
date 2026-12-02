# PocketBrake — Design System v0.1.0 ("Studio")

Complete UI/UX redesign. The technical core (FFmpeg / libx264 / libx265 / AV1,
Media3 Transformer, `HandBrakeCommandBuilder`, `CompressionCoordinator`,
`MediaStoreOutputManager`, foreground service) is **untouched**. Everything in
this document lives in the presentation layer only:
`ui/theme/`, `ui/components/`, `ui/screens/`, `ui/i18n/`, `ui/logs/`
plus presentation config in `model.CompressionModels` (`AppAppearance.SYSTEM`)
and `data.PreferencesAndHistoryRepository` (`clearHistory()` only).

## 1. Visual identity

**"Cinema studio, not a utility."** Dark-first, gradient-led, generous
whitespace, one accent gradient per palette, soft depth instead of flat
grey. The app should feel like a pro video tool (HandBrake / CapCut grade),
not a settings page.

- **Shape:** cards 20dp, pills 16dp, sheets 28dp top, chips 12dp.
- **Depth:** cards use a 1dp gradient-tinted border + 0dp elevation in dark
  (colour, not shadow, carries depth); light theme uses soft shadows.
- **Motion:** 260–420ms, `FastOutSlowInEasing`; spring press scale 0.97;
  staggered list entrances (fade + 24dp slide, 40ms stagger); theme colour
  transitions animated over 420ms.
- **Density:** 8pt grid. Screen padding 20dp horizontal. Section gap 24dp,
  card padding 16–20dp.

## 2. Colour — four real palettes (all functional)

Previously all palettes collapsed to a single violet. Each palette now has
its own gradient trio, hardware accent, surfaces and semantic colours.

| Palette | Gradient (start → mid → end) | Hardware accent | Dark bg / card |
|---|---|---|---|
| **Aurora** (default) | `#8B5CF6` → `#6366F1` → `#22D3EE` | cyan → emerald | `#0A0A13` / `#14141F` |
| **Sunset Cinema** | `#F59E0B` → `#F97316` → `#F43F5E` | orange → rose | `#120B0B` / `#1D1214` |
| **Cyber Emerald** | `#10B981` → `#14B8A6` → `#22D3EE` | emerald → cyan | `#08110E` / `#0F1F1A` |
| **Dynamic** | system `primary` (Material You) | system `primary` | system scheme |

Light variants use `#F7F7FA` backgrounds, white cards, dark text.
AMOLED uses pure-black background with near-black cards.
Semantic colours are shared: success `#34D399` (dark) / `#059669` (light),
warning `#FBBF24` / `#D97706`, error `#FB7185` / `#DC2626`.

`PocketExpressiveColors` keeps its existing field names so every call site
keeps compiling; `primaryBrush` / `hardwareBrush` / `borderBrush` are real
linear gradients again (not a solid).

## 3. Appearance

`AppAppearance`: `SYSTEM` (new — follows the device, resolved with
`isSystemInDarkTheme()`), `DARK`, `LIGHT`, `AMOLED`. Default for existing
users stays `DARK`. Colour changes animate (420ms tween) so switching theme
feels like a transition, not a flash.

## 4. Typography — Vazirmatn kept

Vazirmatn for both Persian and Latin (single family, consistent metrics).
Hierarchy: Display 32/40 ExtraBold (hero numbers), Headline 24/34 Bold,
Title 18/26 Bold, TitleMedium 15/22 SemiBold, Body 15/24, BodySmall 12/18,
Label 14/20 Bold. Numbers that change (estimated size, %) use
`AnimatedRollingText` (vertical roll). Monospace only for the FFmpeg
command preview (always LTR).

## 5. Navigation

Linear flow preserved exactly: Home → Studio → Processing → Result.
New route `SETTINGS` (gear on Home, reachable from anywhere via Home).
Screen transitions: `AnimatedContent`, fade + 1/6-width slide, 260/300ms.
No bottom navigation — the flow is a wizard, and a bottom bar would fight
the sticky Compress CTA. Settings is a full screen with its own top bar
and back action.

## 6. Components (`ui/components/`)

- `AuroraMeshBackground` — flat base + three slow-drifting soft orbs
  (palette gradient colours, ~10% alpha, `InfiniteTransition`, 12–18s).
  Cheap: static `Canvas` blobs, no blur, no per-frame allocation.
- `GlassStudioCard` — gradient-tinted 1dp border, 20dp corners.
- `GradientPillButton` — real gradient fill, spring press 0.97, haptic tick.
- `MorphingEngineToggle` — sliding thumb, HW vs SW (unchanged behaviour).
- `LiquidProgressRing` — gradient arc, 8dp stroke, animated % in the middle.
- `AnimatedRollingText` — rolling number change.
- `ThemePickerSheet` — palette swatches + appearance, restored.
- New in `DesignComponents.kt`: `SectionHeader`, `SettingsRow`,
  `SegmentedChoice`, `PaletteSwatchRow`, `StatTile`, `PocketEmptyState`,
  `PocketErrorState`, `SavingsBar`.
- `CelebrationBurstOverlay` — kept as a no-op for compatibility.

## 7. Screens

- **Home** — hero savings card (gradient, big freed-space number, recent
  count), large gradient pick button + batch card, live background-run
  card with progress, recent compressions as cards with a savings bar and
  codec chip, empty state with illustration icon. Gear → Settings.
- **Studio** — preview hero (16:9, thumbnail, duration/resolution chips),
  preset cards (icon + title + sub), quality slider with live estimate
  card, target-size mode, trim as an expandable card, Advanced as one
  expandable card (engine toggle, codec, RF, speed, fps, audio, toggles,
  LTR command preview), sticky gradient Compress CTA. All controls and
  callbacks identical; only presentation changed.
- **Processing** — large gradient progress ring, file name, stat tiles
  (written / fps / ETA), thermal chip, fallback notice card, waiting
  queue as cards, Cancel as outlined danger button. Error state:
  centred icon + message + Retry + Back Home.
- **Result** — success hero (animated check, huge `-NN%`, before→after
  sizes, animated savings bar), Before/After player card with segmented
  tabs, details card (engine/codec/resolution/time), Share (gradient) +
  Done, delete-original as quiet danger row with confirm dialog.
- **Settings** (new) — grouped: Appearance (System/Dark/Light/AMOLED
  segmented + palette swatches with live preview), Language (فارسی /
  English, RTL/LTR applied immediately), Logs & Diagnostics (diagnostic
  card: version, Android, engine versions, queue/history counts; in-app
  event log list with errors highlighted; Copy diagnostics; Clear log),
  General (About + version + GPLv3 + engine credits; Clear history —
  real, deletes the 15 stored records and resets total saved).

## 8. Logs & Diagnostics — honest scope

The app has **no** log file, no Logcat capture, no crash reporter and no
update check in the core. The Settings log is therefore a real UI-layer
event buffer (`ui/logs/AppLog.kt`): navigation, pick, probe, preview,
start/cancel/retry/complete/fail events with timestamps, kept in memory
and in `cacheDir/pocketbrake-app-log.txt` (max ~200 entries, ring buffer).
Failures log the real `CompressionProgress.errorMessage`. Nothing is
invented: if no events happened yet, the list is empty and says so.
Copy diagnostics copies real device/app facts. No fake update check is
shown — About shows the installed version only.

## 9. Accessibility / i18n / sizes

- All strings come from `AppStrings` (FA/EN); new Settings/log strings
  added in both languages. Layout direction follows language (FA → RTL).
- Touch targets ≥ 48dp. Text never hard-coded in screens.
- Layouts use `LazyColumn` + weight, no fixed heights except media
  previews; verified conceptually for small/large screens (no
  device test available in this environment — see QA notes).

## 10. QA

- `./gradlew testDebugUnitTest` (pins `HandBrakeCommandBuilder` — core,
  untouched, must stay green) and `assembleRelease` run on GitHub Actions
  for every push/tag. Local build is not run in this environment (see
  progress log note on the execution-risk flag).
- Checklist before release: all 5 screens visually consistent, light +
  dark + AMOLED + System, FA RTL + EN LTR, every Settings control wired
  to a real DataStore key, no unfinished screen, no core file modified
  (verify with the changed-files list).

## 11. Reference study (2 Dec 2026, all 10 repos in the brief)

Studied: ComposeCookBook (MIT), Animation Hub (licence not stated),
Awesome Android UI (MIT list), Ramotion components (MIT), Lottie Android
(Apache 2.0), Rive Android (MIT), UI Effects (MIT), Animation Handbook
(MIT), Magic UI (MIT), React Bits (MIT + Commons Clause — ideas only,
no code copied). Adapted as **patterns, not libraries**: spring press
scale, `AnimatedContent` state swaps, segmented control with sliding
pill, staggered list entrances, `animateContentSize` expand/collapse,
native gradient progress ring, rolling number ticker, hold-to-confirm
discipline, and explicit idle/loading/success/error/empty states.
**No new dependencies were added.** Lottie was considered for the
success animation and rejected — the native spring checkmark is cheaper.
Rive was rejected (heavy native runtime + free-export splash).

