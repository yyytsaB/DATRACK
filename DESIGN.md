# DATRACK Design System — Direction A (Evolved Dark-Mint Identity)

> Supersedes the October 2026 visual freeze. Authorizes cohesive UI, typography, component, and widget elevation while preserving all measurement truths and safety boundaries in [PRODUCT.md](PRODUCT.md).

## Register & Aesthetic Direction
- **Impeccable register**: `product` (task-first utility; consistency, legibility, and precision over decoration).
- **Theme**: Restrained near-black & layered charcoal canvas with a single Electric Mint brand accent (`#00F5D4`) reserved strictly for primary actions, active selections, and focus/progress indicators. Semantic pace colors carry status without competing with primary CTAs.

## Palette & Tokens (Single Source of Truth: `Color.kt`)
All screen, sheet, widget, and chart colors must reference semantic tokens in `presentation/theme/Color.kt`. Zero raw `Color(0xFF...)` literals in feature composables.

| Role | Token(s) | Value / Contrast Guidance |
|---|---|---|
| Canvas / Background | `DarkBackground` (`SurfaceBase`) | `#0A0D10` (shared by `themes.xml` windowBackground to eliminate cold-start flash) |
| Primary Card / Sheet | `SurfaceLayer1` | `#131722` |
| Elevated Tile / Input / Selected Chip | `SurfaceLayer2` | `#1F2633` |
| Recessed Stage / Help / Advisory | `SurfaceRecessed` | `#0C0F16` |
| Structural Borders | `DarkOutline`, `BorderHighlight`, `DarkOutlineVariant` | `#262C38`, `#2A3446`, `#1A1F29` |
| Typography Emphasis | `TextHighEmphasis`, `TextMediumEmphasis`, `TextLowEmphasis` | `#FFFFFF`, `#8E99A8` (>= 5.9:1 on `SurfaceLayer1`), `#64748B` (bump contrast where needed for >= 4.5:1 body copy) |
| Primary Brand Accent | `MintPrimary`, `MintOnPrimary`, `MintPrimaryContainer`, `MintOnPrimaryContainer` | `#00F5D4`, `#0A1513`, `#003B33`, `#70FCE7` |
| Semantic Pace Ramp | `PaceOnTrack`, `PaceConservative`, `PaceCalibrating`, `PaceCritical` (+ `*Container`, `*Text`) | Emerald `#05D686`, Cyan `#38BDF8`, Amber `#FBBF24`, Coral `#FF5353` |
| Widget Light Surface | `LightCardSurface`, `LightCardOutline`, `TextLightHigh`, `TextLightMedium` | `#FFFFFF`, `#E5EBF2`, `#10141E`, `#6B7280` |

## Typography
- **Bundled local assets** (zero downloadable-font fallback delay):
  - `OutfitFontFamily`: `res/font/outfit_400.ttf`..`outfit_800.ttf` for display, headings, labels, and body copy.
  - `DmMonoFontFamily`: `res/font/dm_mono.ttf` for tabular numeric readouts, timestamps, byte metrics, and UID metadata (`fontFeatureSettings = "tnum"` where appropriate).
- **Scale & Wrapping**: Fixed `sp` Material 3 scale with `tnum` clarity; all screens, chips, cards, and forms wrap and scroll cleanly through 1.3x+ system font scaling.

## Layout, Navigation & Component Craft
- **5-Tab Navigation**: Home, Promos, History, Alerts, Widgets via `LoadPredictorBottomBar`, keeping the user's familiar mental model with crisp active state indication.
- **TopAppBar Consistency**: Every tab uses standard `TopAppBar` slots (including Home's "Data and support" `IconButton` inside `actions = {}`, never floating over the app bar). App display name in `strings.xml` is `DATRACK`.
- **Touch Targets & Affordances**: Every interactive icon button, filter chip, choice chip, toggle row, and action row meets >= 48 dp minimum touch target size.
- **Unified Sheet & Dialog System**:
  - `PromoEntryDialog` and promo deletion confirmation share the same `ToolSheet` (`SurfaceLayer1`, `OutlinedTextField` tokens, `ToolChoices`, fixed primary footer above IME/navigation bars, 48 dp close button) established in 1.2.1.
- **Honest Data Visualization**:
  - `RadialPaceRing` always displays both quantity and unit (never strips `MB` when remaining < 1 GB on a GB promo).
  - Usage charts (`InteractiveUsageChart`, `DailyUsageTeaserCard`) render `0f` height for zero-byte days and reserve minimum visible bar height strictly for positive byte readings (`bytes > 0`).
- **Motion**: State-driven transitions in the 150–250 ms range (`FastOutSlowInEasing`), respecting reduced-motion preferences; no decorative choreography.

## Glance Home Screen Widgets & Gallery
- **True Adaptive Theme**: `LoadPredictorWidget` binds `LoadPredictorGlanceColorScheme` to real Light (`LightCardSurface` / `TextLightHigh`) and Dark (`SurfaceLayer1` / `TextHighEmphasis`) color providers instead of hardcoding dark-only hex colors.
- **Crisp Vector Assets**: Replace legacy `android.R.drawable.ic_popup_sync` with a custom tinted vector refresh drawable and 48 dp touch target.
- **Honest Gallery Previews**: `WidgetsScreen` clearly labels illustrative demo states whenever no active promo is tracked and accurately explains launcher resizing behavior alongside a single unified pin flow (or clearly framed presets matching actual Glance output).
