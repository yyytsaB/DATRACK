# Tasks — Spec 002 (Direction A UI & Glance Widget Elevation)

- [x] **Slice 1**: Semantic tokens (`Color.kt`, `Theme.kt`), bundled `Outfit` + `DM Mono` TTF fonts (`Type.kt`), dark launch theme (`themes.xml`, `colors.xml`), `DATRACK` branding (`strings.xml`), and launcher icon lint hygiene (`ic_launcher_monochrome.xml`).
- [x] **Slice 2**: Home screen, empty/permission states, TopAppBar `"Data and support"` unification, double-inset fix, and dark system bar styling.
- [x] **Slice 3**: Promos tab 48 dp touch targets, delete `ToolSheet` confirmation, `ToolComponents` tabular mono alignment, and `PromoEntryDialog` unified onto `ToolSheet`.
- [x] **Slice 4**: History (`DailyBreakdownList` zero-byte fix, 220 ms animation, 48 dp pills, `DmMonoFontFamily`) & Alerts (`Switch` tokens, 48 dp toggle rows).
- [x] **Slice 5**: True adaptive Light/Dark Glance widget (`LoadPredictorWidget.kt`), crisp vector `ic_widget_refresh.xml`, and honest `WidgetsScreen` sample/live gallery.
- [x] **Slice 6**: Compose UI semantics tests (`Phase2UiSemanticsTest.kt`, 7 test cases), zero raw hex audit (0 matches outside `Color.kt`), and full `--offline` Gradle verification gate (`183` JVM unit tests passing, `0` failures/skipped; `verification`, `verificationAndroidTest`, `release` APKs assembled; `lintRelease` = `0` errors, `0` code/icon/Compose warnings, only `20` dependency-version notices).
