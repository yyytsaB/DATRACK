# Spec 002 — Direction A UI & Glance Widget Elevation

> Status: Completed — Verified offline (`183` JVM unit tests pass, `0` lint errors, `0` code/icon/Compose warnings; `Phase2UiSemanticsTest` assembled for on-device M4 verification). Governed by [DESIGN.md](../../DESIGN.md) (`impeccable` `register: product`).

## 1. Problem & Intent
DATRACK 1.2.1 retains functional depth, but its presentation layer carries visual inconsistencies left over from partial rollbacks and rushed feature additions:
1. Raw hex `Color(0xFF...)` literals are scattered across screens instead of semantic tokens from `Color.kt`.
2. `Type.kt` fetches `Outfit` via Play Services downloadable fonts (falling back to Roboto offline/cold-start) and omits `DM Mono` for numeric/metadata alignment, even though OFL TTF assets exist in `res/font/`.
3. `themes.xml` uses `Theme.Material.Light.NoActionBar`, flashing a bright white window before Compose paints `#0A0D10`, and `strings.xml` displays `Datrack` instead of `DATRACK`.
4. Several interactive targets fail the 48 dp craft floor (`28.dp` Edit/Delete buttons and `40.dp` SIM filter pills on Promos), and the Home overflow menu floats over the top bar via manual padding instead of `TopAppBar(actions = ...)`.
5. `PromoEntryDialog` uses custom `BasicTextField` wrappers on `#161C28`, and promo deletion uses an unstyled M3 `AlertDialog` instead of the unified `ToolSheet` / token grammar used by 1.2.1 tools.
6. `WidgetsScreen` displays Light/Dark previews and separate 2x1/4x1 pin buttons, while `LoadPredictorWidget` hardcodes `#131722` dark background, uses legacy `android.R.drawable.ic_popup_sync`, and renders unlabeled demo numbers when no promo is active.

Elevating the UI under **Direction A** unifies DATRACK's signature dark-mint identity across every screen, sheet, chart, and launcher widget without sacrificing clarity or honest measurement copy.

## 2. Goals & Non-Goals
### Goals
- Enforce a single semantic token vocabulary (`Color.kt` + `Theme.kt`) with zero raw hex colors in UI composables.
- Wire bundled `Outfit` (400–800) + `DM Mono` TTFs in `Type.kt` (removing `font_certs.xml` and Google Fonts dependency), apply a dark launch theme in `themes.xml`, and standardize app name to `DATRACK`.
- Standardize button/input/chip/sheet affordances across all 5 tabs, `PromoEntryDialog`, and delete confirmation (`ToolSheet` grammar, fixed footer above keyboard, 48 dp minimum touch targets).
- Move Home's "Data and support" icon into `TopAppBar(actions = ...)` with clean semantic labeling.
- Upgrade `LoadPredictorWidget` with true Light/Dark adaptive `ColorProviders`, crisp custom vector refresh icon, and 48 dp touch target; make `WidgetsScreen` previews strictly honest (explicit "Sample preview — no active promo" banner when unconfigured, unified launcher pin guidance).
- Refine contrast, spacing, empty states, and 150–250 ms reduced-motion-aware state transitions across Home, Promos, History, Alerts, and Widgets.
- Add Compose UI & Glance screenshot/semantics tests verifying key screens, 1.3x font scaling, and accessibility labels.

### Non-Goals
- Changing domain forecast math, Room schema v6, WorkManager cadence, or measurement limits.
- Adding new features belonging to Specs `003`–`006` (per-app History tab integration, multi-carrier presets, smart reload reminders, dual-SIM timeline).
- Adopting the earlier `cd12ee9` reference port's layout structure where Direction A intentionally keeps DATRACK's proven 5-tab structure and radial hero gauge.

## 3. Ponytail Check (Ladder of Laziness)
- **Rung 1 (YAGNI)**: Do not build a custom theme engine or dynamic color picker; stick to Direction A dark-mint app + adaptive Light/Dark Glance widget.
- **Rung 2 (Reuse)**: Reuse and promote `ToolComponents.kt` primitives (`ToolSheet`, `ToolPrimary`, `ToolSecondary`, `ToolChoices`, `toolFieldColors`) rather than maintaining duplicate input/button styling inside `PromoEntryDialog.kt`.
- **Rung 4 (Platform Native)**: Use standard Material 3 `TopAppBar`, `NavigationBar`, `ModalBottomSheet`, `OutlinedTextField`, and Android `android:windowBackground` XML rather than custom overlays or splash libraries where unnecessary.
- **Rung 5 (Existing Dependencies)**: Remove `androidx-compose-ui-text-google-fonts` once `Type.kt` uses local `res/font/*.ttf`.

## 4. Confirmed Public Test Seams
1. **`LoadPredictorTypography` & `DmMonoFontFamily` (`presentation/theme/Type.kt`)**
   - Resolved strictly from `R.font.outfit_*` and `R.font.dm_mono` resources (zero Play Services network lookup).
2. **`LoadPredictorGlanceColorScheme` & `LoadPredictorWidget` (`presentation/widget/LoadPredictorWidget.kt`)**
   - Uses theme-aware `ColorProviders(light = ..., dark = ...)` for card surface, primary/secondary ink, and track colors, plus custom vector `ic_widget_refresh` drawable.
3. **Screen & Sheet Semantics Seams (Compose UI Tests via `createComposeRule`)**
   - Home: `"Data and support"` action inside `TopAppBar`, hero balance + unit readout, `"Budgets & reminders"` entry, empty/permission/expired states.
   - Promos: SIM filter pills, `"Add Promo"` FAB, Edit/Delete/Carrier buttons (>= 48 dp clickable semantics), `PromoEntryDialog` form validation & save CTA, delete confirmation bottom sheet.
   - History: range pills (`7D`, `30D`, `Lifetime`), zero-byte bars do not render positive height, bar selection updates inspection badge.
   - Alerts: permission recovery card, `"Budgets & reminders"` entry, 50/80/90/premature switches.
   - Widgets: explicit sample-data indicator when `activeForecast == null`, Light/Dark cards, pin action feedback.

## 5. Data Contracts / Schema Shapes
- Zero Room schema changes (stays v6).
- Zero backup schema changes (stays formatVersion 2).
- `WidgetState` serialization keys remain backward compatible with existing pinned widget instances (`WidgetStatePreferences`).

## 6. Acceptance Scenarios (Given / When / Then)
1. **Scenario 1 — Zero Cold-Start Flash & Bundled Typography**:
   - **Given** a device with no Google Play Services font cache,
   - **When** DATRACK cold-starts into Home,
   - **Then** the window background renders dark `#0A0D10` immediately and `Outfit` + `DM Mono` fonts render from bundled `res/font/` resources.
2. **Scenario 2 — Unified Token & Component Grammar**:
   - **Given** any screen or modal bottom sheet (`PromoEntryDialog`, delete confirmation, Carrier Balance, Budgets & Reminders, Data Diary, Data & Support),
   - **When** inspected at 1.0x and 1.3x font scales with IME open,
   - **Then** all surfaces, borders, inputs, chips, and footer CTAs share `SurfaceLayer1` / `MintPrimary` tokens, primary actions stay reachable above the keyboard, and all touch targets meet >= 48 dp.
3. **Scenario 3 — Adaptive Light/Dark Glance Widget & Honest Gallery**:
   - **Given** the Android launcher set to Light mode vs Dark mode,
   - **When** `LoadPredictorWidget` renders in 2x1 or 4x1 sizes and when `WidgetsScreen` renders with no active promo,
   - **Then** the widget adapts background/text contrast cleanly using `LoadPredictorGlanceColorScheme` and displays a crisp vector refresh button, while `WidgetsScreen` labels sample previews clearly as illustrative.
4. **Scenario 4 — Accessibility & Zero-Error Lint Gate**:
   - **Given** updated themes, typography, screens, and widgets,
   - **When** Compose UI semantics tests and `lintRelease` execute,
   - **Then** all Compose UI tests pass and `lintRelease` reports **0 errors** and clean layout/contrast/touch-target compliance.
