# Spec 003 — First-Class Per-App Mobile Usage on History (M3a)

> Status: Completed — Verified (Slices A1–A3; pure domain math, lazy ViewModel caching & error handling, Direction A `HistoryScreen` per-app attribution section). Governed by [PRODUCT.md](../../PRODUCT.md) and [DESIGN.md](../../DESIGN.md).

## 1. Problem & Intent
DATRACK currently hides per-app UID attribution inside the secondary **Data Diary** modal sheet, forcing users who want to know *which apps* are consuming their prepaid data to leave the **History** tab and run a manual multi-step date query. Elevating per-app attribution directly onto the **History** tab alongside the interactive chart and Daily Breakdown gives users immediate diagnostic clarity ("What burned my data this week?") while staying 100% honest about Android UID attribution limits.

## 2. Goals & Non-Goals
### Goals
- Add a clean `"Daily"` | `"By App"` segmented toggle on the **History** screen right below the interactive usage chart.
- Lazily query `MobileAppUsageSource` via `MobileAppUsageGateway` only when `"By App"` is selected (or refreshed while active), caching rows per promo/time-range selection to avoid redundant `NetworkStatsManager` queries.
- Populate optional `packageName` on single-package UIDs in `MobileAppUsageSource` (using only existing `<queries>` launchable-app intent visibility; no `QUERY_ALL_PACKAGES`) so `HistoryScreen` can render real app icons with crisp vector fallbacks for shared UIDs, removed apps (`-4`), tethering (`-5`), and unlabeled system UIDs.
- Compute pure domain reconciliation metrics via `HistoryAppAttributionSummary` showing `App-attributed total`, `Device total`, unattributed difference or Android delayed-stats variance notice, and per-row share percentage of device total.
- Preserve `"Data Diary"` for CSV export and custom date windows.

### Non-Goals
- Adding `QUERY_ALL_PACKAGES` permission.
- Querying Wi-Fi traffic or per-SIM app usage (`NetworkStatsManager` stays `ConnectivityManager.TYPE_MOBILE` with `subscriberId = null`).
- Persisting per-app historical rows inside Room.

## 3. Ponytail Check (Ladder of Laziness)
- **Rung 2 (Reuse)**: Reuse existing `MobileAppUsageSource`, `MobileAttribution.aggregate`, `UsageChartMath.barHeightFraction`, `ToolChoices`/Direction A tokens, and `DmMonoFontFamily`.
- **Rung 1 (YAGNI)**: Do not add search/sort controls or background workers for UID attribution; lazy on-demand query per selected time range is sufficient.

## 4. Confirmed Public Test Seams
1. **`HistoryAppAttributionSummary` & `MobileUidUsage` (`domain/model/DataDiary.kt`)**
   - Overflow-safe `attributedTotalBytes` summation, `unattributedDiffBytes`, `exceedsDeviceTotal`, `shareFraction(rowBytes)`, and default `packageName: String? = null`.
2. **`HistoryViewModel` (`presentation/history/HistoryViewModel.kt`)**
   - Default `HistoryBreakdownTab.DAILY` does not trigger `MobileAppUsageGateway.query(...)`.
   - `selectBreakdownTab(HistoryBreakdownTab.BY_APP)` queries exact `[max(promo.startTimestamp, now - range.windowMs), min(now, promo.expirationTimestamp ?: now)]` window, caches rows when toggling back/forth, invalidates on `setTimeRange(...)`, and handles `UsageAccessDeniedException` without clearing `dailyBuckets`.
3. **`MobileAppUsageSource` (`data/stats/MobileAppUsageSource.kt`)**
   - Populates `packageName` exclusively when `packages.size == 1`.

## 5. Acceptance Scenarios
1. **Given** a promo active on the **History** tab, **When** `"Daily"` is active, **Then** zero UID queries run and existing Daily Breakdown works identically.
2. **Given** the user taps `"By App"`, **When** attribution loads for the active time range (`7D`, `30D`, or `Lifetime`), **Then** per-app rows display resolved labels/icons, UID share %, proportional bars, and device-vs-UID reconciliation disclosure.
3. **Given** `UsageAccessDeniedException` or empty attribution is returned, **When** `"By App"` renders, **Then** a clear notice and `48 dp` retry CTA appear without losing daily buckets.
