# Spec 006 — Dual-SIM Combined Allowance & Validity Timeline (M3d)

> Status: Completed — Verified (`DualSimTimelineTest`, `DualSimTimelineCard`, `Phase3UiSemanticsTest`; zero raw hex, Android 10+ device-total disclosure). Governed by [PRODUCT.md](../../PRODUCT.md) and [DESIGN.md](../../DESIGN.md).

## 1. Problem & Intent
Prepaid users with Dual-SIM configurations (e.g., Smart Magic Data on SIM 1 + Globe/DITO promo on SIM 2) often juggle multiple saved promos across SIM slots, but `PromoManagementScreen` only presents a flat list with no combined remaining balance summary or chronological expiry timeline.

## 2. Goals & Non-Goals
### Goals
- Add a pure domain calculator `DualSimTimeline` (`domain/model/DualSimTimeline.kt`) summarizing SIM 1 + SIM 2 remaining balances (using live `activeForecast.dataRemainingBytes` for the active promo and `promo.remainingBytes(promo.lastSyncDataUsedBytes)` for inactive saved promos, `0L` for expired promos) and ordering entries chronologically (non-expired timed soonest-expiry first, then non-expired no-expiry, then expired).
- Render a read-only `DualSimTimelineCard` on `PromoManagementScreen` whenever promos exist on both `SIM_1` and `SIM_2`.
- Explicitly disclose Android 10+'s platform boundary: mobile traffic is measured device-wide across SIMs, and inactive SIM balances reflect their last synced snapshot.

### Non-Goals
- Querying per-SIM stats via `SubscriptionManager` or `subscriberId != null` (`NetworkStatsManager` stays `TYPE_MOBILE`, `subscriberId = null`).
- Dual concurrent active burn-rate forecasting engines or Room schema changes.

## 3. Confirmed Public Test Seams
1. **`DualSimTimeline` (`domain/model/DualSimTimeline.kt`)**
   - Combined totals, `hasBothSims`, expired zeroing, chronological sorting, `nextExpiringEntry`, and overflow-safe summation (`DualSimTimelineTest.kt`).
2. **`DualSimTimelineCard` (`presentation/promo/DualSimTimelineCard.kt`)**
   - Displays combined balance, SIM 1/SIM 2 breakdown, chronological entries, and Android 10+ disclosure (`Phase3UiSemanticsTest.kt`).
