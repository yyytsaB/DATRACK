# Tasks — Spec 003 (Per-App Mobile Usage on History — M3a)

- [x] **Slice A1**: Pure `HistoryAppAttributionSummary` domain math + optional `MobileUidUsage.packageName` & single-package population in `MobileAppUsageSource.kt` (`HistoryAppAttributionTest.kt` RED -> GREEN).
- [x] **Slice A2**: Lazy & range-aware `BY_APP` attribution loading + caching in `HistoryViewModel` & `HistoryUiState` (`HistoryViewModelAppUsageTest.kt` RED -> GREEN).
- [x] **Slice A3**: Direction A `PerAppUsageSection.kt` + `HistoryScreen.kt` integration (48 dp tabs/rows, app icons with vector fallbacks, reconciliation disclosure).
