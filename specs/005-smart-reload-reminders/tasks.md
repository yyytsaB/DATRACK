# Tasks — Spec 005 (Configurable Smart Reload Reminders — M3c)

- [x] **Slice C1**: `AdvisorySettings.reloadLeadHours` + backward-compatible JSON + `AdvisoryPolicy.eligible` smart reload evaluation (`SmartReloadReminderPolicyTest.kt` RED -> GREEN).
- [x] **Slice C2**: Wire `reloadLeadHours` & forecast evaluation across `AdvisoryService`, `UsageSyncWorker`, `PromoViewModel`, `AdvisoryViewModel`, and `AdvisoryControls` (`AdvisoryViewModelTest.kt` RED -> GREEN).
