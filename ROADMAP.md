# DATRACK — Product & Architectural Roadmap

> Managed with **Wayfinder** (fog triage & milestone ordering), **Superpowers SDD** (`ROADMAP.md` -> `specs/NNN-<feature>/spec.md` -> `tasks.md`), **TDD** (red-green vertical slices at confirmed seams), **Ponytail** (Ladder of Laziness), and **Impeccable** (`register: product`).

---

## 1. Wayfinder Triage

### CLEAR (Ready for Spec / Execution)
- **M0 — Build Stabilization, Ponytail Cleanup, Lint Hygiene & SDD Foundation**: Align Gradle/AGP/Kotlin/KSP/Room versions, enable Room schema export (`exportSchema = true`), remove scaffolding dead code/resources, fix mechanical lint warnings, restore bundled `Outfit` + `DM Mono` TTF assets, and update `PRODUCT.md`, `DESIGN.md`, `ROADMAP.md`, and Specs `001`–`002`.
- **M1 — Architecture Refactor & Correctness Fixes** ([spec.md](specs/001-architecture-and-correctness/spec.md), [tasks.md](specs/001-architecture-and-correctness/tasks.md)): Fix `RadialPaceRing` `< 1 GB` unit-stripping bug and zero-usage chart bar floor bug; introduce shared `AppContainer` on `DatrackApplication` (eliminating 5-ViewModel duplicate repository construction); fix `MainActivity` tab-switch worker spam; move startup recovery off main-thread `runBlocking`; remove `StaticFieldLeak`s in `AlertsViewModel` and `WidgetsViewModel`; extract tool-sheet logic into testable ViewModels.
- **M2 — Direction A UI & Glance Widget Elevation** ([spec.md](specs/002-ui-and-widget-elevation/spec.md)): Unify color/surface tokens (zero raw hex outside `Color.kt`), wire bundled `Outfit` + `DM Mono` fonts, apply dark launch `themes.xml` (`DATRACK` app name, no white flash), elevate all 5 tabs and sheets (48 dp touch targets, `TopAppBar` overflow, unified `PromoEntryDialog` & delete sheet), deliver true adaptive Light/Dark Glance widgets with vector icons and honest gallery previews, and add Compose UI tests.
- **M3a — First-Class Per-App Mobile Usage on History** (`specs/003-per-app-history/spec.md`): Elevate existing `MobileAppUsageSource` UID attribution directly onto the `History` tab alongside the chart and daily breakdown, with resolved app icons, proportional bars, shared-UID/unresolved transparency, and honest device-vs-UID total disclosures.
- **M3c — Configurable Smart Reload Reminder** (`specs/005-smart-reload-reminders/spec.md`): Add user-configurable lead-time alerts (e.g., 12h / 24h / 48h) before *predicted* depletion via existing `WorkManager` evaluation (distinct from actual-expiry reminders).
- **M3d — Dual-SIM Combined Allowance & Validity Timeline** (`specs/006-dual-sim-timeline/spec.md`): Add a read-only combined SIM 1 + SIM 2 planning timeline across saved promos, explicitly disclosing that Android 10+ isolates mobile byte counters device-wide rather than per SIM.

### FOG (Unknowns / Spikes / Content / Decisions)
- [x] `[SPIKE]` **M0 Gradle/Kotlin/KSP/Room build alignment**: Verify `kotlin = "2.2.10"`, `ksp = "2.3.6"` (or `2.2.10-2.0.2`), `room = "2.7.2"`, and `kotlinx-serialization-json = "1.7.3"` compile all 157 unit tests, assemble Verification/Release APKs, export Room schema `6.json`, and run cleanly `--offline` under JDK 17.
- [x] `[CONTENT]` **M3b Multi-Carrier Presets (`specs/004-multi-carrier-presets`)**: Verified current Philippine prepaid promo lineups (Smart, Globe, DITO, TM, GOMO) via search; Ponytail Rung 1 decided keeping carrier/peso metadata inside `PromoPresets.kt` with zero Room schema (`6`) or Backup format (`2`) bump.
- [x] `[DECISION]` **M4 Release Signing Keystore for Fresh New-Phone Install**: Fresh production install (`com.loadpredictor` `1.3.0`, `versionCode = 6`) on OPPO `CPH2755` (Android 16 / SDK 36) signed with local `~/.android/debug.keystore` (`androiddebugkey`, SHA-256 `ebaa64b8c9aedc7a24f2d1ca9f251fc57030d52b8a77cead2d5013504838bf9b`).

### DEFERRED (Explicitly Out of Scope)
- `NotificationListenerService` telco SMS/notification balance auto-sync
- Offline promo recommendation engine (requires curated telco pricing DB)
- Community promo database, cloud sync, user accounts, or remote backends
- In-app purchases, ads, or monetization
- Multi-bucket split-pool tracking (e.g., separate 5G-only bonus vs app-restricted buckets)
- `READ_SMS` / `RECEIVE_SMS`, `QUERY_ALL_PACKAGES`, telco web scraping, or local VPN packet capture

---

## 2. Ordered Vertical Milestone Graph

```
M0: Build Stabilization, Cleanup & SDD Foundation
 │  Blocked by: [SPIKE] M0 Gradle/Kotlin/KSP/Room build alignment
 ▼
M1: Architecture & Correctness (specs/001-architecture-and-correctness)
 │  Blocked by: M0 complete + Spec 001 approval
 ▼
M2: Direction A UI & Widget Elevation (specs/002-ui-and-widget-elevation)
 │  Blocked by: M1 complete + Spec 002 approval
 ├──────────────────────────┬──────────────────────────┬──────────────────────────┐
 ▼                          ▼                          ▼                          ▼
M3a: Per-App History       M3b: Multi-Carrier Presets M3c: Smart Reload Reminder M3d: Dual-SIM Timeline
 (specs/003)                (specs/004)                (specs/005)                (specs/006)
 Blocked by: M2             Blocked by: M2 + [CONTENT] Blocked by: M2             Blocked by: M2
 └──────────────────────────┴──────────────────────────┴──────────────────────────┘
                            │
                            ▼
M4: New-Phone Hardware Verification, Release Install & Multi-Day Reliability Soak
    Blocked by: M2 (and chosen M3 slices) + [DECISION] Release keystore + Physical phone connected via USB
```

---

## 3. Milestone Details

| ID | Milestone | Spec / Tasks | Gate / Exit Criteria |
|---|---|---|---|
| **M0** | Build Stabilization & SDD Foundation (**DONE**) | `ROADMAP.md`, `specs/001`, `specs/002` | `testVerificationUnitTest` (157 pass), `assembleVerification`, `assembleVerificationAndroidTest`, `assembleRelease`, `lintRelease` (0 errors, reduced warnings), `app/schemas/.../6.json` generated, `--offline` green |
| **M1** | Architecture & Correctness (**DONE**) | [spec](specs/001-architecture-and-correctness/spec.md) · [tasks](specs/001-architecture-and-correctness/tasks.md) | All 6 vertical slices TDD-verified (180 unit tests pass); 0 `StaticFieldLeak` warnings; `< 1 GB` ring unit + 0-byte bar regression tests pass |
| **M2** | Direction A UI & Widget Elevation (**DONE**) | [spec](specs/002-ui-and-widget-elevation/spec.md) · [tasks](specs/002-ui-and-widget-elevation/tasks.md) | Zero raw hex outside `Color.kt`; local `Outfit` + `DM Mono` fonts; dark launch theme (`DATRACK`); adaptive Light/Dark Glance widgets & gallery; `183` JVM unit tests pass; `lintRelease` 0 errors / 0 code warnings; `Phase2UiSemanticsTest` assembled for M4 device run |
| **M3a** | Per-App Mobile Usage on History (**DONE**) | [spec](specs/003-per-app-history/spec.md) · [tasks](specs/003-per-app-history/tasks.md) | UID attribution surfaced on History (`Daily` \| `By App`), resolved icons/fallbacks, lazy range-cached queries, device-total reconciliation (`HistoryAppAttributionTest`, `HistoryViewModelAppUsageTest` pass) |
| **M3b** | Multi-Carrier Presets (**DONE**) | [spec](specs/004-multi-carrier-presets/spec.md) · [tasks](specs/004-multi-carrier-presets/tasks.md) | Verified PH carrier presets (Smart, Globe, DITO, TM, GOMO) + carrier-grouped picker in `PromoEntryDialog`, no Room schema bump (`PromoPresetsCatalogTest` passes) |
| **M3c** | Smart Reload Reminder (**DONE**) | [spec](specs/005-smart-reload-reminders/spec.md) · [tasks](specs/005-smart-reload-reminders/tasks.md) | Configurable predicted-depletion lead time (`Off` / `12h` / `24h` / `48h`) across timed & no-expiry promos, notification `2103` + anti-re-fire keys, backward-compatible JSON (`SmartReloadReminderPolicyTest`, `AdvisoryViewModelTest` pass) |
| **M3d** | Dual-SIM Combined Timeline (**DONE**) | [spec](specs/006-dual-sim-timeline/spec.md) · [tasks](specs/006-dual-sim-timeline/tasks.md) | Read-only SIM 1 + SIM 2 balance summary & chronological timeline with Android 10+ device-total disclosure (`DualSimTimelineTest`, `Phase3UiSemanticsTest` pass; Phase 3 gate: `204` JVM tests pass, `lintRelease` 0 errors / 0 code warnings) |
| **M4** | Hardware Verification & Install (**DONE — multi-day soak ready**) | Verification Checklist | `SafeTestRunner` (`39` tests, `0` failures) passed on `com.loadpredictor.releasecheck.audit`; `1.0x`/`1.3x` font-scale screenshots verified; temporary verification packages removed; offline gate (`204` JVM unit tests, `lintRelease`) passed; signed production `com.loadpredictor` `1.3.0` (`versionCode = 6`) installed & launched cleanly on OPPO `CPH2755` |
