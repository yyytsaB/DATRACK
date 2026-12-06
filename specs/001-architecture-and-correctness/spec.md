# Spec 001 — Architecture Refactor & Correctness Fixes

## 1. Problem & Intent
DATRACK 1.2.1 contains five architectural and correctness issues identified during the codebase audit:
1. **Hero ring unit-stripping bug**: `RadialPaceRing` splits `remainingFormatted` on space and renders only `parts[0]` above `"of $totalAllowanceFormatted"`. When a GB promo drops below 1 GB, `DataFormatter.formatDataPair` returns `"850 MB"` paired with `"24.0 GB"`, causing the hero gauge to display `"850"` / `"of 24.0 GB"` (silently omitting `"MB"`).
2. **Zero-usage chart distortion**: `InteractiveUsageChart` (`coerceIn(0.04f, 1f)`) and `DailyUsageTeaserCard` (`coerceIn(0.12f, 1f)`) force 0-byte days to draw positive-height bars.
3. **Cold-start & lifecycle inefficiencies**:
   - `MainActivity` eagerly initializes 5 ViewModels, each creating separate `PromoRepositoryImpl`/`UsageRepositoryImpl` instances that simultaneously query `NetworkStatsManager` on `DataOperationGate`.
   - `MainActivity`'s `LaunchedEffect(lifecycleOwner, currentDestination)` enqueues `WorkManagerScheduler.enqueueImmediateSync(..., "foreground_entry")` on every bottom-tab switch.
   - `DatrackApplication.onCreate()` executes `runBlocking(Dispatchers.IO)` on the main thread during startup recovery.
4. **Lint `StaticFieldLeak`s**: `AlertsViewModel` and `WidgetsViewModel` hold direct `Context` fields flagged by Android Lint.
5. **Untestable secondary tool sheets**: `AdvisoryControls`, `CarrierBalanceDialog`, `DiaryDialog`, and `DataToolsDialog` call services and `System.currentTimeMillis()` directly inside `@Composable`, preventing JVM unit testing of their state transitions and error handling.

Fixing these establishes a clean, testable foundation before Phase 2 UI elevation and Phase 3 feature specs.

## 2. Goals & Non-Goals
### Goals
- Preserve exact numeric and unit accuracy on `RadialPaceRing` across both MB and GB transitions.
- Ensure 0-byte usage buckets render flat `0f` height while positive small-byte days remain visible.
- Introduce a lightweight `AppContainer` on `DatrackApplication` sharing singletons across ViewModels and workers.
- Move pending-restore startup recovery off blocking `onCreate()`, guarded cleanly by `DataOperationGate`.
- Ensure foreground entry triggers one sync per `ON_START` lifecycle transition rather than on every tab switch.
- Eliminate `StaticFieldLeak` warnings in `AlertsViewModel` and `WidgetsViewModel` using interface/lambda or application-safe collaborators.
- Extract ViewModels (or pure state holders) with injectable `TimeProvider` for Budgets/Reminders, Carrier Balance, Data Diary, and Data & Support tools, backed by JVM unit tests.

### Non-Goals
- Visual redesign, token unification, font bundling, or Glance theme changes (covered in Spec `002`).
- Room schema changes or backup document format changes (schema stays v6; backup stays v2).
- New user-facing product features (covered in Specs `003`–`006`).

## 3. Ponytail Check (Ladder of Laziness)
- **Rung 1 (YAGNI)**: No Hilt, Dagger, or Koin DI framework; no generic `BaseViewModel` or `MviMiddleware` hierarchy.
- **Rung 2 (Reuse)**: Reuse existing `AppDatabase`, `PromoRepositoryImpl`, `UsageRepositoryImpl`, `BackupService`, `CarrierBalanceService`, `AdvisoryService`, `DiaryService`, `LocalDiagnostics`, `TimeProvider`, and `DataOperationGate`.
- **Rung 6 (Inline & Direct)**: Use plain pure Kotlin functions/value types (`HeroBalanceDisplay`, `UsageChartMath`) for display & chart math rather than UI-coupled wrappers, and a single plain Kotlin `AppContainer(context: Context)` class.

## 4. Confirmed Public Test Seams
All tests target public interfaces only (no mocking of private internals or tautological math):
1. **`HeroBalanceDisplay.from(remainingBytes: Long, totalAllowanceBytes: Long): HeroBalanceDisplay`**
   - Package: `com.loadpredictor.presentation.dashboard` (pure Kotlin, JVM-testable)
   - Returns `data class HeroBalanceDisplay(val primaryValue: String, val unitLabel: String?, val totalLabel: String)` where unit is preserved distinctly when remaining unit differs from total unit or displayed cleanly alongside the number.
2. **`UsageChartMath.barHeightFraction(bytes: Long, maxBytes: Long, minPositiveFraction: Float = 0.04f): Float`**
   - Package: `com.loadpredictor.presentation.common` (pure Kotlin, JVM-testable)
   - Returns `0f` when `bytes <= 0L` or `maxBytes <= 0L`; returns `(bytes.toFloat() / maxBytes.toFloat()).coerceIn(minPositiveFraction, 1f)` when `bytes > 0L`.
3. **`AppContainer` (`DatrackApplication.container`)**
   - Exposes shared lazy instances of `AppDatabase`, `PromoRepository`, `UsageRepository`, `GetActivePromoUseCase`, `GetDailyUsageBreakdownUseCase`, `GetActiveBurnForecastUseCase`, and `TimeProvider`.
4. **`AlertsViewModel` & `WidgetsViewModel` context-free constructors**
   - `AlertsViewModel(alertPreferencesDataSource, notificationHelper, requestSync: () -> Unit)`
   - `WidgetsViewModel(getActivePromoUseCase, getActiveBurnForecastUseCase, widgetPinController: WidgetPinController)`
   - Zero `Context` fields stored on any `ViewModel` subclass.
5. **`ForegroundSyncPolicy` / `MainActivity` + `DatrackApplication` startup**
   - `StartupRecoveryCoordinator` launches `BackupService.recoverPending()` on `CoroutineScope(SupervisorJob() + Dispatchers.IO)` without blocking `onCreate()`, while setting/preserving `DataOperationGate` recovery state synchronously if a journal file exists before launching.
   - `MainActivity` enqueues `foreground_entry` sync once per `ON_START` lifecycle event, while tab switches trigger only the newly selected tab's foreground `refresh()`.
6. **Tool ViewModels with injectable `TimeProvider`**:
   - `CarrierBalanceViewModel` (`compare`, `apply`, `undo`, `resetComparison`)
   - `AdvisoryViewModel` (`save`, `refreshTodayUsage`)
   - `DiaryViewModel` (`load`, `loadApps`, `buildCsv`)
   - `DataToolsViewModel` (`exportConfiguration`, `stageBackup`, `saveSafetyBackup`, `restoreStaged`, `retryRecovery`, `buildSupportReport`)

## 5. Data Contracts / Schema Shapes
- Room database remains **version 6** with zero entity/migration changes.
- Backup JSON remains **formatVersion 2** with zero contract changes.
- `WorkManagerScheduler` input keys (`"trigger"`, `"requestedAt"`) remain unchanged.

## 6. Acceptance Scenarios (Given / When / Then)
1. **Scenario 1 — Sub-1 GB Remaining on GB Promo (`RadialPaceRing` / `HeroBalanceDisplay`)**:
   - **Given** a 24 GB promo (`25,769,803,776` bytes) with `850 MB` (`891,289,600` bytes) remaining,
   - **When** `HeroBalanceDisplay.from(remaining, total)` is computed,
   - **Then** the hero display preserves `"850 MB"` (never stripping `"MB"` to `"850"` next to `"of 24.0 GB"`).
2. **Scenario 2 — Zero-Byte Day Chart Scaling (`UsageChartMath`)**:
   - **Given** a 7-day breakdown where 2 days have `0L` bytes and 5 days have positive usage up to `2 GB`,
   - **When** `UsageChartMath.barHeightFraction` is evaluated for each day,
   - **Then** `0L` days return `0f`, while a tiny positive day (`1024L` bytes) returns `minPositiveFraction` (`> 0f`).
3. **Scenario 3 — Context-Free `AlertsViewModel` & `WidgetsViewModel`**:
   - **Given** `AlertsViewModel` and `WidgetsViewModel` refactored to accept callback/interface collaborators instead of `Context`,
   - **When** toggles or pin requests execute and `lintRelease` runs,
   - **Then** behavior matches all existing tests and `lintRelease` reports **0 `StaticFieldLeak` warnings**.
4. **Scenario 4 — Shared `AppContainer` & Non-Spamming Tab Switches**:
   - **Given** `DatrackApplication` initialized with `AppContainer`,
   - **When** all ViewModels are obtained and the user switches between Home -> Promos -> History -> Alerts -> Widgets,
   - **Then** they share the same repository singletons and switching tabs does **not** enqueue additional `WorkManager` `"foreground_entry"` jobs.
5. **Scenario 5 — Non-Blocking Startup Recovery Guard**:
   - **Given** a pending `restore-target.json` journal exists on disk at cold start,
   - **When** `DatrackApplication.onCreate()` executes,
   - **Then** `onCreate()` does not block the main thread on `runBlocking` IO, `DataOperationGate` blocks premature writes until async recovery completes, and recovery clears the gate upon completion (or marks `isRecoveryRequired = true` on failure).
6. **Scenario 6 — Testable Tool ViewModels**:
   - **Given** deterministic `TimeProvider` and service/repository fakes,
   - **When** `CarrierBalanceViewModel`, `AdvisoryViewModel`, `DiaryViewModel`, and `DataToolsViewModel` execute validation, happy-path mutations, and error paths,
   - **Then** observable `StateFlow` states transition predictably with 0 Android UI dependencies.
