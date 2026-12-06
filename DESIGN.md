# DATRACK Design System — Tactile Instrument (1.4.0 Rebrand)

> Establishes the 1.4.0 adaptive Light & Dark "Tactile Instrument" visual identity while preserving all measurement truths and safety boundaries in [PRODUCT.md](PRODUCT.md).

## Register & Aesthetic Direction
- **Impeccable register**: `product` (pocket telemetry meter; crisp contrast, purposeful hierarchy, zero system-app drabness).
- **Adaptive Light & Dark Theme**: Follows Android system Night Mode by default (`AppThemeMode.SYSTEM`) with persistent in-app override (`System` | `Light` | `Dark`) accessible via the Home TopAppBar toggle or the "Data and support" sheet.
- **Color Strategy**: Cool-Alabaster daylight (`#F2F3F5`) & Matte Carbon dark (`#101114`) anchored by **Signal Orange** (`#FF5C28` Dark / `#CF3408` Light) for primary brand actions, active navigation, and live telemetry accents. Semantic pace colors carry forecast state without visual noise.

## Palette & Tokens (Single Source of Truth: `Color.kt` + `Theme.kt`)
All screen, sheet, widget, and chart colors reference `DatrackTheme.colors.*` (or `GlanceTheme.colors.*`) populated by `TactileDarkColors` / `TactileLightColors` in `presentation/theme/Color.kt`. Zero raw `Color(0xFF...)` literals appear outside `Color.kt`.

| Role | Dark Token (`TactileDarkColors`) | Light Token (`TactileLightColors`) |
|---|---|---|
| Canvas / Background | `#101114` (Matte Carbon) | `#F2F3F5` (Cool Alabaster) |
| Primary Surface (`surface1`) | `#181A1F` | `#FFFFFF` |
| Elevated Surface (`surface2`) | `#23262E` | `#E9ECEF` |
| Recessed Stage (`surfaceRecessed`) | `#131519` | `#E4E7EC` |
| Structural Borders (`outline` / `outlineVariant`) | `#2A2E38` / `#20232B` | `#D1D6DE` / `#E2E6EC` |
| Typography (`textHigh` / `textMedium` / `textLow`) | `#F5F6F8` / `#A2AAB8` / `#7E8796` | `#111316` / `#4B5362` / `#5D6676` |
| Brand Accent (`primary` / `onPrimary` / `primaryContainer`) | `#FF5C28` / `#0D0F12` / `#3B1A0E` | `#CF3408` / `#FFFFFF` / `#FDECE6` |
| Semantic Pace (`OnTrack`, `Conservative`, `Warning`, `Calibrating`, `Critical`) | `#10D876`, `#38BDF8`, `#FFB020`, `#A78BFA`, `#FF4D4F` | `#0A8A4B`, `#0369A1`, `#B45309`, `#6D28D9`, `#C81E1E` |

## Typography & Brand Mark
- **Bundled local assets** (zero runtime font download delay):
  - `SpaceGroteskFontFamily`: `res/font/space_grotesk_400.ttf`..`700.ttf` for display titles, navigation, sheets, and body copy.
  - `JetBrainsMonoFontFamily`: `res/font/jetbrains_mono_400.ttf`..`700.ttf` for tabular remaining balances, percentages, telemetry timestamps, burn rates, and UID counts.
- **Logo & App Icon**:
  - Adaptive vector launcher icon (`ic_launcher_foreground.xml`, `ic_launcher_background.xml`, `ic_launcher_monochrome.xml`): crisp white geometric D-housing enclosing 3 stepped Signal Orange meter bars on a Matte Carbon dial casing.
  - Top bar (`DatrackBrandBar.kt`): Matching vector `DatrackBrandMark` + upright bold `SpaceGrotesk` **`DATRACK`** wordmark.

## Hero Dashboard & Component Craft
- **Instrument Faceplate (`LiveForecastHeroSection`)**: Precision `16 dp` bordered container housing promo context, `JetBrains Mono` update stamp, SIM pill, calibrated 360° **Tactile Instrument Radial Dial** (`TactileFuelGauge` / `RadialPaceRing` with 48 bezel tick marks, centered `JetBrains Mono` remaining figure + `%` pill, and tip indicator pip), and depletion headline + `PaceBadge`.
- **3-Column Readout Rail (`DashboardStatChips`)**: Unified hairline-divided container (`Daily avg`, `Days left` / `Validity`, `At this pace`) replacing three separate small cards.
- **Cold-Start Themes**: `values/themes.xml` (`#F2F3F5`) + `values-night/themes.xml` (`#101114`) prevent launch flash in both Light and Dark mode.

## 3-Widget Jetpack Glance Suite & Gallery
Registered separately in `AndroidManifest.xml` so launchers list each layout directly:
1. **`DATRACK · Strip (4×1)` (`DatrackWideWidget`)**: Remaining balance + `of total` + pace/ETA + inline `28 dp` refresh button on row 1; 24-segment hardware fuel bar on row 2.
2. **`DATRACK · Mini (2×1)` (`LoadPredictorWidget`)**: Balance + inline `24 dp` refresh button on row 1; compact `S1/S2 · ETA` status line; 12-segment fuel bar (seamlessly upgrades to `4×1` or `4×2` if resized).
3. **`DATRACK · Card (4×2)` (`DatrackCardWidget`)**: Brand + promo/SIM header + refresh button; `25 sp` balance + pace badge; 24-segment gauge; daily burn rate + projected depletion date footer.
- **Gallery (`WidgetsScreen`)**: Includes interactive Dark/Light preview toggle and individual `Pin 4×1 Strip`, `Pin 2×1 Mini`, and `Pin 4×2 Card` buttons with honest sample banners when unconfigured.
