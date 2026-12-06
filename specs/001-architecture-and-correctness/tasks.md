# Tasks 001 — Architecture Refactor & Correctness Fixes (Vertical Slices)

> Status: Ready for Red-Green TDD after Spec 001 approval. Complete one slice at a time (`RED -> GREEN -> VERIFY`).

- [x] **Slice 1 — Preserve MB Unit on Hero Balance Display (`RadialPaceRing`)**
  - **Target Seam:** `HeroBalanceDisplay.from(remainingBytes: Long, totalAllowanceBytes: Long)`
  - **Red Test Assertion:** Assert `HeroBalanceDisplay.from(891_289_600L, 25_769_803_776L)` yields `primaryValue == "850"`, `unitLabel == "MB"`, and `totalLabel == "of 24.0 GB"`; and for `18.8 GB` remaining on `24 GB`, yields `primaryValue == "18.8"`, `unitLabel == "GB"`, `totalLabel == "of 24.0 GB"`.
  - **Minimal Implementation Scope:** Add `HeroBalanceDisplay.kt` in `presentation/dashboard/` and wire it into `RadialPaceRing.kt`.
  - **Verification Command:** `.\gradlew.bat testVerificationUnitTest --tests "com.loadpredictor.presentation.dashboard.HeroBalanceDisplayTest" --offline`

- [x] **Slice 2 — Zero-Byte Bar Scaling Math (`InteractiveUsageChart` & `DailyUsageTeaserCard`)**
  - **Target Seam:** `UsageChartMath.barHeightFraction(bytes: Long, maxBytes: Long, minPositiveFraction: Float)`
  - **Red Test Assertion:** Assert `UsageChartMath.barHeightFraction(0L, 1_073_741_824L, 0.04f) == 0f` and `UsageChartMath.barHeightFraction(1_024L, 1_073_741_824L, 0.04f) == 0.04f`.
  - **Minimal Implementation Scope:** Add `UsageChartMath.kt` in `presentation/common/` and wire it into `InteractiveUsageChart.kt` and `DailyUsageTeaserCard.kt`.
  - **Verification Command:** `.\gradlew.bat testVerificationUnitTest --tests "com.loadpredictor.presentation.common.UsageChartMathTest" --offline`

- [x] **Slice 3 — Context-Free `AlertsViewModel` & `WidgetsViewModel` (Zero `StaticFieldLeak`)**
  - **Target Seam:** `AlertsViewModel(...)` constructor and `WidgetsViewModel(..., WidgetPinController)`
  - **Red Test Assertion:** Update `AlertsViewModelTest` and `WidgetsViewModelTest` to construct ViewModels without `Context` and verify toggle sync callback + `WidgetPinController.requestPin()` / `isPinSupported()` behavior.
  - **Minimal Implementation Scope:** Refactor `AlertsViewModel.kt`, `WidgetsViewModel.kt`, add `WidgetPinController` interface/impl, update `MainActivity` factory calls, and verify `lintRelease` drops both `StaticFieldLeak` warnings.
  - **Verification Command:** `.\gradlew.bat testVerificationUnitTest --tests "com.loadpredictor.presentation.alerts.AlertsViewModelTest" --tests "com.loadpredictor.presentation.widget.WidgetsViewModelTest" lintRelease --offline`

- [x] **Slice 4 — Shared `AppContainer` & Non-Blocking Startup Recovery**
  - **Target Seam:** `DatrackApplication.container` (`AppContainer`) and `StartupRecoveryCoordinator.recoverAsync(...)`
  - **Red Test Assertion:** JVM unit test verifying `StartupRecoveryCoordinator` marks `DataOperationGate` blocked synchronously when a pending journal exists before launching async recovery, executes recovery off the calling thread, and unblocks `DataOperationGate` upon completion (or sets `isRecoveryRequired` on failure).
  - **Minimal Implementation Scope:** Create `AppContainer.kt` and `StartupRecoveryCoordinator.kt`; update `DatrackApplication.kt` (remove `runBlocking`), `MainActivity.kt`, and ViewModel `provideFactory` methods to reuse `AppContainer`.
  - **Verification Command:** `.\gradlew.bat testVerificationUnitTest --offline`

- [x] **Slice 5 — Lifecycle-Scoped Foreground Sync (Eliminate Tab-Switch Worker Spam)**
  - **Target Seam:** `ForegroundSyncCoordinator.onForegroundStart(...)` & `MainActivity` destination effect
  - **Red Test Assertion:** Unit test verifying `onForegroundStart` dispatches `"foreground_entry"` once per `ON_START` lifecycle event, while switching active `NavDestination` refreshes only the selected screen without re-enqueuing `WorkManagerScheduler`.
  - **Minimal Implementation Scope:** Extract `ForegroundSyncCoordinator` / separate `LaunchedEffect(lifecycleOwner)` (`ON_START` sync) from `LaunchedEffect(currentDestination)` (active-tab UI refresh) in `MainActivity.kt`.
  - **Verification Command:** `.\gradlew.bat testVerificationUnitTest --offline`

- [x] **Slice 6 — Testable Tool ViewModels (`CarrierBalance`, `Advisory`, `Diary`, `DataTools`)**
  - **Target Seam:** `CarrierBalanceViewModel`, `AdvisoryViewModel`, `DiaryViewModel`, `DataToolsViewModel` (each taking service/repository interfaces + `TimeProvider`)
  - **Red Test Assertion:** Unit tests for each ViewModel covering validation errors, happy-path state transitions (`compare -> apply -> undo`, `save` budget/expiry, `load -> byApp`, `stageBackup -> saveSafety -> restore`), and cancellation propagation without invoking `System.currentTimeMillis()` in composables.
  - **Minimal Implementation Scope:** Create the 4 ViewModels (cleanly formatted Kotlin), wire `CarrierBalanceDialog.kt`, `AdvisoryControls.kt`, `DiaryDialog.kt`, `DataToolsDialog.kt` as thin UI shells over `StateFlow`, and add unit tests.
  - **Verification Command:** `.\gradlew.bat testVerificationUnitTest lintRelease --offline`
