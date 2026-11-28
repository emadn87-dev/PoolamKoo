# Architecture — PoolamKoo (پولم‌کو؟!)

This document explains how the code fits together and how
to extend it without breaking consistency. Product requirements live in
`docs/superpowers/specs/2026-11-13-poolamko-design.md`.

## 1. Layers & dependency direction

```
┌────────────────────────────────────────────────────────────────┐
│ ui/<feature>   XScreen.kt (stateless Compose) + XViewModel.kt  │
│ ui/components  UiState states, charts, pickers, shared rows    │
│ ui/navigation  Routes, NavHost, bottom bar                     │
│ ui/theme       M3 + Material You + forced RTL + Vazirmatn      │
└───────────────▲────────────────────────────────────────────────┘
                │ StateFlow<UiState<T>> / suspend calls
┌───────────────┴────────────────────────────────────────────────┐
│ domain/logic   BalanceCalculator, ReportCalculator,            │
│                CardCalculator (pure)                           │
│ domain/model   Category, BankCard, Transaction, AppSettings…   │
└───────────────▲────────────────────────────────────────────────┘
                │ domain models only
┌───────────────┴────────────────────────────────────────────────┐
│ data/repository  Repositories + Mappers (entity ↔ domain)      │
│ data/backup      BackupManager (JSON/CSV via SAF)              │
│ data/local       Room: PoolamDatabase, DAOs, entities, seed    │
└────────────────────────────────────────────────────────────────┘
        di/AppContainer wires everything; util/* is shared leaf code
```

Rules:
- Dependencies point downward only. `domain/*` and `util/*` have **no Android imports**
  (except `DateTimeUtils` using `java.time`), which is why they are JVM-unit-testable.
- Room entities/DAOs never appear in UI or domain code; repositories map them
  (`data/repository/Mappers.kt`).
- All wiring happens in `di/AppContainer.kt` (created once in `PoolamApp.onCreate`).
  There is no DI framework; the container exposes repositories, `BackupManager`, and one
  `viewModelFactory` with an `initializer {}` per ViewModel.

## 2. State management pattern

Every screen follows the same shape (canonical example: `ui/dashboard/DashboardViewModel.kt`):

```kotlin
class XViewModel(container: AppContainer) : ViewModel() {
    private val refresh = MutableStateFlow(0)

    val settings = container.settingsRepository.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val state = refresh.flatMapLatest {
        combine(container.transactionRepository.observeAll(), settings) { txns, s ->
            /* pure calculation from domain/logic */
        }.map { UiState.Content(it) as UiState<XData> }
            .catch { emit(UiState.Error(it.message ?: "خطا در بارگذاری اطلاعات")) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    fun retry() { refresh.value++ }
}
```

- `UiState` (`ui/components/States.kt`) is sealed: `Loading`, `Empty`, `Error(message)`,
  `Content(data)`. Screens render `LoadingState` / `EmptyState` / `ErrorState(onRetry)` /
  content. Empty vs Content is decided from real data (e.g. no transactions), never faked.
- Room `Flow`s make everything reactive: any insert/update/delete re-emits and all screens
  recompute automatically. There is no manual cache invalidation.
- Screens collect with `collectAsStateWithLifecycle()` and get the VM via
  `viewModel(factory = container.viewModelFactory)`.
- One-shot UI events (snackbar, navigation) are handled in the screen or via VM callbacks;
  delete-undo in History re-inserts the exact entity through `TransactionRepository.reinsert`.

## 3. Database schema (Room, version 2)

DB file: `poolamko.db`. Schemas export to `app/schemas/com.poolamko.app.data.local.PoolamDatabase/`.

| Table | Columns | Notes |
|---|---|---|
| `categories` | id PK auto, name, type (INCOME/EXPENSE), iconKey, colorArgb (Long), isDefault, isFallback, sortOrder | 11 expense + 4 income defaults seeded on first run (`SeedData`). One fallback per type («سایر», «سایر درآمد»). |
| `bank_cards` | id PK auto, name, bankName?, colorArgb (Long), initialBalance (Long), sortOrder | User-defined bank-card profiles (never seeded). No fallback card exists. |
| `transactions` | id PK auto, type, amount (Long), title, categoryId FK→categories RESTRICT, timestamp (epoch ms), note?, createdAt, updatedAt, cardId? FK→bank_cards SET_NULL | Indices on categoryId, timestamp, cardId. `TransactionWithCategory` = `@Embedded` + two `@Relation`s. |
| `settings` | id PK = 1 (single row), themeMode, currencyUnit, usePersianDigits, initialBalance (Long) | Upserted; `SettingsRepository.observe()` falls back to `AppSettings()` defaults. |

- Enums persist via `Converters` (name strings).
- Card assignment is **optional**: `cardId = null` means «بدون کارت» (cash); such
  transactions count only toward the global balance. Deleting a card lets the FK
  `ON DELETE SET NULL` move its transactions to unassigned — no reassignment step needed.
- Per-card balance lives in `CardCalculator`: `card.initialBalance + Σ card income −
  Σ card expense` (independent from the global settings `initialBalance`).
- Category delete flow (CategoriesViewModel): count usages → confirm dialog →
  `reassignCategory(fromId, fallbackId)` → delete category. FK is RESTRICT, so reassignment
  must happen first.
- Restore flow (`BackupManager.restore`): validate `schemaVersion` (1 or 2) + FK integrity
  for both categories and cards, then `db.withTransaction { deleteAll + insertAll }` —
  cards are inserted before transactions; atomic, no partial state.
- Migration history: `MIGRATION_1_2` (`data/local/Migrations.kt`) created `bank_cards` and
  added nullable `transactions.cardId`; SQLite cannot ALTER-add a FK, so the transactions
  table is recreated and copied.

### Migration procedure (any schema change)

1. Change the entity in `data/local/entity/Entities.kt`.
2. Bump `version` in `PoolamDatabase` and write a `Migration(old, new) { db -> ... }`
   (SQL `ALTER TABLE` / recreate-and-copy). Put migrations in `data/local/` (e.g. `Migrations.kt`).
3. Register: `Room.databaseBuilder(...).addMigrations(MIGRATION_1_2).build()` in `AppContainer`.
4. Build (`assembleDebug`) — KSP writes the new `app/schemas/.../<version>.json`. Keep these
   files; they are the contract for future migrations.
5. Never `fallbackToDestructiveMigration()` — losing user financial data is unacceptable.
6. If the change touches backup DTOs, bump `BackupDto.schemaVersion` and keep `restore`
   able to read older versions (or reject them with a clear Persian error).

## 4. Domain logic (pure, tested)

- `BalanceCalculator`: `currentBalance`, `sumByType`, `sumInRange`, `monthNet`,
  `balanceBefore`, `runningBalances`. Balance formula:
  `initialBalance + Σ income − Σ expense` — all `Long`.
- `CardCalculator`: `cardBalance`, `cardBalances` — per-card balances over the
  card-filtered transaction list with the card's own `initialBalance` seed.
- `ReportCalculator`: `dashboard`, `bucketsForMonths`, `categoryStats`, `balanceTrend`,
  `report`, `groupHistory`. Month key = `jalaliYear * 12 + (jalaliMonth - 1)`; ranges come
  from `DateTimeUtils.monthRange(monthKey, zone)` returning `EpochRange(start, endExclusive)`.
- History grouping: transactions → `HistoryDay` → `HistoryMonth`, with per-transaction
  `balanceAfter` computed from running balances (newest-first display). When a card filter
  is active, running balances are recomputed over just that card's transactions with its
  initial balance as seed.
- Tests (`app/src/test/java/com/poolamko/app/`): `JalaliDateTest` (anchor dates incl.
  1403-01-01 ↔ 2024-03-20, leap years), `MoneyFormatterTest`, `BalanceCalculatorTest`,
  `ReportCalculatorTest`, `CardCalculatorTest` — 30 tests. Add tests here for any new pure logic.

## 5. Jalali calendar & money formatting

- `util/JalaliDate.kt`: self-contained Borkowski/jdf algorithm (Long arithmetic, no deps).
  `gregorianToJalali` / `jalaliToGregorian`, `daysInMonth`, `isLeap` (Nowruz-span based),
  `weekDayIndex = (dayOfWeek.value + 1) % 7` (Saturday = 0), month/weekday names,
  `formatShort/formatLong/formatMonthYear`.
- Storage is always epoch millis UTC. Local-day boundaries use `ZoneId.systemDefault()`
  (`DateTimeUtils.startOfDay`, `monthRange`). Never store Jalali fields in the DB.
- `util/PersianDigits.kt`: codepoint-based conversion (Persian 0x06F0, Arabic-Indic 0x0660,
  separator 0x066C) — avoids source-encoding pitfalls. `toLatin`/`parseAmount` accept both
  digit sets so users can type either.
- `util/MoneyFormatter.kt`: grouping with `٬`/`,`, `formatSigned` (+/−), `formatCompact`
  for chart axes, `parse` for input. The currency label is appended from settings (تومان default).

## 6. UI system

- Theme (`ui/theme/Theme.kt`): M3 light/dark schemes from a finance palette (emerald/teal/gold,
  `IncomeGreen`/`ExpenseRed`), Material You dynamic color on API 31+ when theme = SYSTEM-follow,
  `PoolamColors` extension via `LocalPoolamColors` for semantic finance colors, chart hue lists
  per light/dark. **RTL is forced here** with `CompositionLocalProvider(LocalLayoutDirection ...)`.
  Theme mode (LIGHT/DARK/SYSTEM) comes from settings; `MainActivity` observes it.
- Typography: bundled Vazirmatn (`res/font/vazirmatn_{regular,medium,bold}.ttf`).
- Charts (`ui/components/charts/Charts.kt`): custom Canvas engine — `BarChart`,
  `GroupedBarChart` (income vs expense), `LineChart` (balance trend), `DonutChart` (category
  share). Animated with `Animatable`/`animateFloatAsState`; data classes `BarEntry`,
  `BarGroup`, `LinePoint`, `DonutSlice`. Vico was deliberately replaced (no donut support,
  unstable API at the time); keep charts dependency-free.
- Pickers (`ui/components/Pickers.kt`): Jalali date picker (grid, month navigation with
  day-clamping), category picker, icon picker (keys from `IconCatalog`), color picker.
- Icons: `util/IconCatalog.kt` maps 36 string keys → rounded Material icons. To add an icon,
  add one map entry + include the key in `pickerKeys`; nothing else changes.
- Launcher icon: raster PNG mipmaps generated from the user's logo (tight square mark,
  transparent padding, LANCZOS). **No adaptive-icon XML** — it would zoom/crop the mark.
  In-app full logo: `res/drawable-nodpi/logo.png`, shown with `ContentScale.Fit`.
  Regeneration: a local, out-of-repo PIL script.

## 7. Navigation

`ui/navigation/Routes.kt` — 5 tab routes + `add_edit?transactionId={transactionId}`
(optional Long arg, default `-1L` = create) + `cards` (non-tab, opened from Settings).
`PoolamNavHost` wires screens; tabs navigate via
`navigateToTab` (popUpTo start destination, saveState/restoreState, launchSingleTop).
Add/Edit reads the arg through `SavedStateHandle` (`createSavedStateHandle()` in the
`AppContainer` initializer) and loads the existing transaction for editing.

## 8. Backup & export

`data/backup/BackupManager.kt` + `BackupDtos.kt` (kotlinx.serialization):
- JSON: `{ schemaVersion: 2, exportedAt, settings, cards, categories, transactions }` — full
  restore. File name suggestion includes app name + Jalali date. Restore accepts schema
  versions 1 (pre-cards: empty cards list, null cardIds) and 2, validates FKs for both
  categories and cards, then replaces all tables inside one Room transaction.
- CSV: transactions only, UTF-8 **BOM** (Excel-friendly Persian), proper quoting/escaping,
  Jalali date column + epoch column + `card` column (card name, empty when unassigned).
- Both use SAF (`CreateDocument` / `OpenDocument`) from SettingsScreen — no storage permission.
- Changing DTO shape ⇒ bump `schemaVersion`, keep backward-compatible restore or show a clear
  Persian error. Never silently drop data on restore.

## 9. Adding a new feature — checklist

1. Domain: model fields in `domain/model`, pure calculation in `domain/logic` + unit tests.
2. Data: entity/DAO changes (+ migration if schema changes), mapper updates, repository method.
3. DI: expose new repo/manager from `AppContainer`; add VM initializer if new VM.
4. UI: `ui/<feature>/XScreen.kt` + `XViewModel.kt` following the StateFlow/UiState pattern;
   reuse `ui/components`; all strings Persian inline; handle Loading/Empty/Error.
5. Navigation: route + NavHost entry (+ tab if it is a main section).
6. Backup: include new persisted data in DTOs if it must survive restore.
7. Verify: `assembleDebug` + `testDebugUnitTest`; state honestly that device UI testing is
   pending (no emulator in this environment).

## 10. Build environment (why it looks unusual)

Official repositories are the default (`gradlePluginPortal()`/`google()`/`mavenCentral()`),
so the project builds anywhere, including CI. Aliyun Maven mirrors are opt-in for networks
where `dl.google.com` is blocked: build with `-PuseMirror=true` (or put `useMirror=true` in
your user-level `gradle.properties`). Other deliberate choices:

- KSP plugin-marker bypass: `pluginManagement.resolutionStrategy.eachPlugin` maps
  `com.google.devtools.ksp` → `symbol-processing-gradle-plugin` (the marker POM is broken on
  the mirror; the real artifact resolves fine).
- `android.builder.sdkDownload=false` + explicit `buildToolsVersion = "35.0.0"` (AGP would
  otherwise demand 34.0.0, which mirror-assembled SDKs may not have).
- JDK: use a real JDK 21 (e.g. Temurin; JDKs much newer than 21 are risky for AGP 8.7.3).
  Pass `JAVA_HOME` per command; do not hardcode it in `gradle.properties`.
- SDK: platform android-35 + build-tools 35.0.0, licenses accepted; `local.properties` points
  to it and is gitignored.
- Non-ASCII (Persian) project path: `android.overridePathCheck=true` is required, the Gradle
  wrapper cannot run (JVM cannot read jars under a non-ASCII path — invoke the cached
  distribution directly), and unit tests must be compiled from an ASCII-path copy because
  the Kotlin compiler mangles classpath jar URLs under such paths (KT-42281 family).
  `assembleDebug` works in-place. See the build prerequisites in `README.md`.

Do not remove these workarounds unless a full online build against official repos is
verified first.