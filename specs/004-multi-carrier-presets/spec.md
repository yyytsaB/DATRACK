# Spec 004 — Multi-Carrier Philippine Prepaid Presets (M3b)

> Status: Completed — Verified (`PromoPresetsCatalogTest`, zero raw hex, compiles with `androidTest`; no schema/backup bump per Ponytail Rung 1). Governed by [PRODUCT.md](../../PRODUCT.md) and [DESIGN.md](../../DESIGN.md).

## 1. Problem & Intent
DATRACK's original preset strip listed only 5 illustrative items (`GigaSurf 99`, `GigaSurf 149`, `Giga Video 50`, `Magic Data`, `GoSURF 50`), omitting major Philippine prepaid lineups (Smart `All Data` / `Power All` / tiered `Magic Data`, Globe `Go` / `Go+`, DITO `Level-Up`, TM `EasySURF`, and GOMO No-Expiry packs). Expanding presets cleanly into a carrier-grouped picker lets users configure their actual promo in two taps without memorizing open-access allowances.

## 2. Goals & Non-Goals
### Goals
- Introduce `PromoCarrier` (`SMART`, `GLOBE`, `DITO`, `TM`, `GOMO`) and expand `PromoPreset` with `carrier` and optional `illustrativePricePhp` in `PromoPresets.kt`.
- Group quick presets in `PromoEntryDialog` by carrier + `"Custom"`, defaulting new entries to a timed promo (`PromoPresets.DEFAULT_PRESET` — Smart `All Data 99`, `6 GB`, `7 days`).
- Disclose honestly in both `PromoEntryDialog` and `PromoManagementScreen` that presets reflect illustrative open-access data allowances and do not track separate app-restricted bonus pools.

### Non-Goals & Ponytail Decision
- **No Room schema 6 -> 7 bump or Backup format v3**: Keeping `carrier` and `illustrativePricePhp` inside the static preset catalog (`PromoPresets.kt`) avoids a speculative persistence migration because no burn-rate, widget, export, or alert computation reads stored carrier/price fields (Ponytail Rung 1 YAGNI). If a user later edits a preset name, they have full control over `Promo.name`.
- No promo recommendation engine or live telco scraping.

## 3. Confirmed Public Test Seams
1. **`PromoPresets` & `PromoCarrier` (`presentation/promo/PromoPresets.kt`)**
   - Every `PromoCarrier` has >= 2 presets in `PromoPresets.presetsFor(carrier)`.
   - All presets have unique non-blank `title`, `allowanceBytes > 0`, `durationDays == null || durationDays > 0`, and positive `illustrativePricePhp` when set.
   - Smart `Magic Data` & `GOMO` presets have `durationDays == null`; timed Smart/Globe/DITO/TM packs have `durationDays > 0`.
   - `PromoPresets.DEFAULT_PRESET.durationDays != null`.
2. **`PromoEntryDialog` (`presentation/promo/PromoEntryDialog.kt`)**
   - Selecting carrier + preset populates promo name, allowance, unit, and validity cleanly while preserving custom promo entry and validation.
