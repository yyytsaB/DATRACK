# DATRACK
<!-- impeccable:product-schema 1 -->
## Platform
android
## Register
product
## Users and purpose
Philippine prepaid mobile data users who manually configure their promo and want clear, honest insight into remaining allowance, validity, burn pace, daily/app usage, and estimated depletion.
## Stack
Kotlin, Jetpack Compose (Material 3), Room (schema 6), DataStore Preferences, WorkManager, and Jetpack Glance. 100% native Android with zero backend, cloud sync, or cross-platform layers.
## Current direction
Starting from the verified 1.2.1 baseline (`9755a86`), DATRACK is undergoing structured elevation under Wayfinder, Superpowers SDD, TDD, Ponytail, and Impeccable (`register: product`):
- **Direction A UI & Widget Elevation**: Evolve DATRACK's signature dark-mint identity with unified surface/color tokens, bundled local `Outfit` and `DM Mono` typography, consistent Material 3 controls and bottom sheets across all 5 tabs, 48 dp touch targets, honest zero-usage charts, dark launch theme, and true Light/Dark adaptive Glance widgets.
- **Architectural Hardening**: Shared application dependency container, async startup recovery, decoupled foreground/tab sync, testable ViewModels for secondary tools, and bug fixes for `< 1 GB` hero display and zero-byte chart bars.
- **Planned Feature Specs**: First-class per-app mobile usage on History, multi-carrier PH promo presets (Smart, Globe, DITO, TM, GOMO), configurable predicted-depletion reload reminders, and a dual-SIM allowance/expiry planning timeline.
## Platform truths & safety boundaries
- Measurements use `NetworkStatsManager` (`ConnectivityManager.TYPE_MOBILE`, `subscriberId = null`) and cover device-total mobile data across all SIMs—never isolated per-SIM billing or carrier-authoritative balances, and never zero-rated/app-restricted promo buckets.
- Strictly prohibited: `READ_SMS` / `RECEIVE_SMS`, `QUERY_ALL_PACKAGES`, telco web scraping, reverse-engineered carrier APIs, VPN packet capture, and monetization/cloud backends.
- Instrumentation is strictly restricted by `SafeTestRunner` to `com.loadpredictor.releasecheck.audit`.
- Room migrations are strictly additive/non-destructive (`exportSchema = true`).
- Existing `1.2.1` capabilities remain core: manual carrier balance reconciliation with undo/history, daily advisory budgets, actual-expiry reminders, CSV Data Diary, mobile UID usage breakdown, versioned configuration backup/restore with durable recovery journal, and bounded local diagnostics export.
