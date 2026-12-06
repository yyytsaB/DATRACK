# Spec 005 — Configurable Smart Reload Reminders Before Predicted Depletion (M3c)

> Status: Completed — Verified (`SmartReloadReminderPolicyTest`, `AdvisoryPolicyTest`, `AdvisoryViewModelTest`; backward-compatible JSON & v2 backup decoding). Governed by [PRODUCT.md](../../PRODUCT.md) and [DESIGN.md](../../DESIGN.md).

## 1. Problem & Intent
DATRACK's existing advisory reminders (`AdvisorySettings.expiryHours`) only fire relative to a promo's saved *actual* calendar expiration timestamp (ignoring non-expiring promos such as Magic Data and GOMO), while the 12-hour `PREMATURE_DEPLETION` alert only compares predicted depletion against expiration rather than giving users a user-configurable lead-time nudge before their *predicted data depletion* arrives. Adding an optional predicted-depletion reload reminder lead time (`Off` / `12 hours` / `24 hours` / `48 hours`) lets users reload proactively for both timed and no-expiry promos.

## 2. Goals & Non-Goals
### Goals
- Add `val reloadLeadHours: Int? = null` (`null`, `12`, `24`, `48`) to `AdvisorySettings` with validation and 100% backward-compatible Kotlinx JSON deserialization for existing backup v1/v2 documents.
- Evaluate smart reload reminders inside `AdvisoryPolicy.eligible(...)` using the computed `BurnForecast` for active, non-expired promos (both timed and no-expiry) whenever `estimatedDepletionTimestamp` is within `(now, now + reloadLeadHours * 3_600_000L]` and pace is `ON_TRACK`, `CONSERVATIVE`, or `BURNING_FAST`.
- Track anti-re-fire keys (`"reload:${promo.id}:${promo.correctionRevision}:$leadHours"`) in `AdvisoryPreferences` and post/cancel notification ID `2103` cleanly in `AdvisoryService` / `UsageSyncWorker` / `PromoViewModel`.
- Expose `"Smart reload reminder"` (`Off`, `12 hours`, `24 hours`, `48 hours`) inside the existing `"Budgets & reminders"` (`AdvisoryControls`) sheet with honest estimate disclosure.

### Non-Goals
- Automatic carrier reload/purchasing, telco balance polling, or increasing `WorkManager` background cadence beyond existing periodic/immediate syncs.
- Bumping Room schema (`6`) or Backup `formatVersion` (`2`).

## 3. Confirmed Public Test Seams
1. **`AdvisorySettings` & `AdvisoryPolicy` (`domain/model/AdvisorySettings.kt`)**
   - Validation allows `null`, `12`, `24`, `48`; legacy JSON without `reloadLeadHours` decodes with `null`.
   - `AdvisoryPolicy.eligible(..., forecast)` emits notification `2103` within lead time for both timed and no-expiry active promos, skips calibrating/depleted/expired states, and scopes anti-re-fire key to promo, `correctionRevision`, and lead hours.
2. **`AdvisoryViewModel` (`presentation/tools/AdvisoryViewModel.kt`)**
   - Hydrates and saves `reloadLeadHours` alongside daily budget and expiry reminder hours.
