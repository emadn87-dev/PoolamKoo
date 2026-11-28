# پولم‌کو؟! — Design Spec

- **Date:** 2026-11-13
- **Status:** Approved (architecture A) — implemented & compiled; see `docs/ARCHITECTURE.md` for the as-built architecture
- **App name (everywhere):** `پولم‌کو؟!`
- **Package:** `com.poolamko.app`

## 1. Overview & Goals

A native Android app for **manual** personal income/expense tracking and financial analysis. Fully Persian (Farsi), RTL, Material Design 3 + Material You, modern/minimal/professional. All data stored **locally and permanently** (Room). No automatic or fabricated financial data is ever generated. Every button, form, chart, and CRUD operation must genuinely work — no demo/stub.

Balance formula (exact):

```
currentBalance = initialBalance + Σ(income.amount) − Σ(expense.amount)
```

All money is integer (`Long`) in the configured currency unit (default Toman) → no floating-point error.

## 2. Decisions Locked (from brainstorming)

| Topic | Decision |
|---|---|
| Build/run path | Full real project + install Android SDK + real Gradle compile (`assembleDebug`) to verify. Final run on the owner's device/emulator. |
| Architecture | **A: single-module + manual DI (`AppContainer`) + MVVM + Repository + Room + StateFlow** |
| Calendar | **Jalali (Shamsi)** for display, grouping, monthly reports, date picker. Internal storage = epoch millis (UTC). |
| Currency | Default **Toman**, adjustable in settings (Rial / custom). |
| Charts | **Custom Compose Canvas engine** (`ui/components/charts/Charts.kt`). Vico 2.x was the original choice but was replaced during implementation: no donut support and unstable API. |
| Backup/export | **Full JSON** (restorable) **+ CSV** of transactions, via Storage Access Framework. |
| Font | **Vazirmatn** bundled in `res/font`. |
| JDK for build | Portable **Temurin JDK 21** beside project (system JDK 25 too new for reliable AGP/Gradle). |

## 3. Non-Goals / Constraints

- No backend, no network calls at runtime, no accounts, no ads, no analytics SDKs.
- No auto-generated/sample transactions. DB starts empty (only seeded categories + default settings).
- No multi-currency conversion; a single configurable unit label.
- No cloud sync. Backup is a local file chosen by the user.
- `minSdk 26` (Android 8.0) → `java.time` available without desugaring. Material You dynamic color on API 31+, graceful fallback below.

## 4. Tech Stack & Versions

Known-good set (exact patch versions verified on Maven at setup):

- Kotlin **2.0.21** + Compose Compiler Gradle plugin (Kotlin 2.0 style).
- Compose BOM **2024.12.01** (Compose 1.7.x, Material3 1.3.1), `material-icons-extended`.
- AGP **8.7.3**, Gradle wrapper **8.11.1**.
- Room **2.6.1** with **KSP** (`2.0.21-1.0.28`).
- Navigation-Compose **2.8.5**.
- Lifecycle (`viewmodel-compose`, `runtime-compose`) **2.8.7**.
- kotlinx-coroutines **1.9.0**, kotlinx-serialization-json **1.7.3** (+ serialization plugin).
- Activity-Compose **1.9.3**, Core-KTX **1.15.0**.
- Charts: custom Compose Canvas engine (bar/grouped-bar/line/donut), animated, RTL-aware — replaced Vico 2.x (no donut, unstable API).
- `compileSdk 35`, `targetSdk 35`, `minSdk 26`.
- Repos: `google()`, `mavenCentral()`. No JitPack (Jalali conversion is internal).

## 5. Architecture & Package Layout

Single Gradle module `:app`. Layering: **UI (Compose) → ViewModel (StateFlow<UiState>) → Repository → Room/DAO**. Manual DI via `AppContainer` created in `Application`. Pure domain helpers are unit-testable without Android.

```
com.poolamko.app
├── PoolamApp.kt            // Application; holds AppContainer
├── MainActivity.kt         // setContent { PoolamTheme { PoolamApp(...) } }, edge-to-edge, RTL
├── di/AppContainer.kt      // builds DB, DAOs, repos, formatters; ViewModel factory
├── data/
│   ├── local/
│   │   ├── PoolamDatabase.kt
│   │   ├── Converters.kt
│   │   ├── entity/{TransactionEntity, CategoryEntity, SettingsEntity}.kt
│   │   └── dao/{TransactionDao, CategoryDao, SettingsDao}.kt
│   ├── repository/{TransactionRepository, CategoryRepository, SettingsRepository, BackupRepository}.kt
│   └── backup/{BackupManager.kt, BackupDtos.kt}
├── domain/
│   ├── model/{Transaction, Category, AppSettings, TransactionType, MonthlySummary, CategoryStat, DashboardModel, HistoryGroup, ReportModel}.kt
│   └── logic/{BalanceCalculator, ReportCalculator}.kt   // pure, tested
├── ui/
│   ├── theme/{Color, Type, Shape, Theme}.kt
│   ├── navigation/{Routes.kt, PoolamNavHost.kt, BottomBar.kt}
│   ├── components/{AmountText, EmptyState, LoadingState, ErrorState, SectionCard, JalaliDatePicker, CategoryPicker, IconPicker, ColorPicker, TransactionRow, ConfirmDialog, charts/*}.kt
│   ├── dashboard/{DashboardScreen, DashboardViewModel}.kt
│   ├── addedit/{AddEditTransactionScreen, AddEditViewModel}.kt
│   ├── history/{HistoryScreen, HistoryViewModel}.kt
│   ├── reports/{ReportsScreen, ReportsViewModel}.kt
│   ├── categories/{CategoriesScreen, CategoriesViewModel, CategoryEditor}.kt
│   └── settings/{SettingsScreen, SettingsViewModel}.kt
└── util/{JalaliDate, MoneyFormatter, PersianDigits, DateTimeUtils, IconCatalog}.kt
```

Each ViewModel exposes a single `StateFlow<XUiState>`; screens use `collectAsStateWithLifecycle()`. UiState is a sealed interface: `Loading`, `Empty`, `Content(data)`, `Error(message, retry)`. One-shot events (navigate, snackbar, undo) via `Channel`/`SharedFlow`.

## 6. Data Model

### TransactionEntity (`transactions`)
| Field | Type | Notes |
|---|---|---|
| id | Long | PK, autoGenerate |
| type | TransactionType | INCOME / EXPENSE (stored as String) |
| amount | Long | positive, whole currency units |
| title | String | required, non-blank |
| categoryId | Long | FK → categories.id (indexed) |
| timestamp | Long | epoch millis UTC; the transaction date/time |
| note | String? | optional |
| createdAt | Long | epoch millis |
| updatedAt | Long | epoch millis |

### CategoryEntity (`categories`)
| Field | Type | Notes |
|---|---|---|
| id | Long | PK auto |
| name | String | unique per type |
| type | TransactionType | INCOME / EXPENSE |
| iconKey | String | key into `IconCatalog` (Material icon) |
| colorArgb | Long | ARGB color |
| isDefault | Boolean | seeded defaults |
| sortOrder | Int | display order |

**Seeded expense defaults (11, from spec):** سوپرمارکت و مواد غذایی، رستوران و کافه، تفریح و سرگرمی، پوشاک، حمل‌ونقل، خرید شخصی، قبض و خدمات، سلامت و درمان، آموزش، سفر، سایر.
**Seeded income defaults:** حقوق، پاداش، درآمد متفرقه، سایر درآمد.
Each gets a distinct icon + color. A non-deletable fallback category **«سایر»** (expense) and **«سایر درآمد»** (income) exist for reassignment on delete.

### SettingsEntity (`settings`, single row id = 1)
| Field | Type | Default |
|---|---|---|
| id | Int | 1 |
| themeMode | String | SYSTEM (LIGHT/DARK/SYSTEM) |
| currencyUnit | String | "تومان" |
| usePersianDigits | Boolean | true |
| initialBalance | Long | 0 |

### Relations & DAOs
- `TransactionWithCategory` (embedded category) for list/detail reads.
- **TransactionDao:** observe all (desc by timestamp), insert/update/delete, filtered query (type, categoryId, text, epoch range), `SUM(amount)` grouped by type within range, count per category, distinct-category count per month, monthly aggregates. Returns `Flow`.
- **CategoryDao:** observe by type / all, insert/update/delete, get by id.
- **SettingsDao:** `observeSettings(): Flow<SettingsEntity?>`, `upsert`.
- DB seeding: on first creation (`RoomDatabase.Callback.onCreate`) insert default categories + settings row via a coroutine scope.

## 7. Financial & Calendar Logic (pure, unit-tested)

### Money
- Amounts are `Long`. Parsing user input strips separators/Persian digits → `Long`; reject ≤ 0 or overflow.
- `MoneyFormatter.format(amount, unit, persianDigits)`: thousands separator `٬`, optional Persian digits `۰۱۲۴۵۶۸۹`, unit suffix. Income prefixed `+`, expense `−` in UI where relevant.

### Balance (`BalanceCalculator`)
- `currentBalance(initial, txns) = initial + Σincome − Σexpense`.
- `runningBalance(initial, sortedAscTxns)`: list of balance-after-each (for history "effect on balance" and balance trend).
- `monthNet(txns, monthRange)`, `previousMonthEndBalance(initial, txns, monthStart)` = balance of all txns with `timestamp < monthStart`.
- Dashboard "change vs last month": `currentBalance − previousMonthEndBalance` (= this month net), plus trend vs last month net.

### Jalali (`JalaliDate`)
- Internal: epoch millis ↔ `Instant` → `ZonedDateTime(ZoneId.systemDefault())` → `LocalDate` → Jalali (year, month, day) via standard Borkowski/JDN algorithm. No external dependency.
- API: `fromEpoch(millis, zone)`, `toEpochStartOfDay(y,m,d,zone)`, `today(zone)`, `daysInMonth(y,m)`, `isLeap(y)`, `monthKey(y,m) = y*12 + (m-1)`, `addMonths`, `format` (e.g. `۱۴۰۳/۰۸/۲۳` and `۲۳ آبان ۱۴۰۳`), weekday (شنبه…جمعه).
- **Month range** = `[toEpochStartOfDay(y,m,1), toEpochStartOfDay(nextMonth,1))` in system zone. "Current month" from today's Jalali y/m.
- Unit tests against known anchors (e.g. Gregorian 2024-03-20 ↔ Jalali 1403-01-01; 2025-03-21 ↔ 1404-01-01; leap-year boundaries; month lengths 31/30/29).

### Reports (`ReportCalculator`)
Pure functions over a transaction list producing: monthly income/expense totals (last N Jalali months), category share for a selected month, top expense category, purchase count per category, daily average expense (month total ÷ elapsed days), per-month expense totals, diversity = distinct categories used per month, current-vs-previous month delta (% and absolute). All from real data only.

## 8. UI/UX System

- **Material3 + Material You:** `dynamicLightColorScheme/dynamicDarkColorScheme` on API 31+; otherwise a committed finance palette — income green family, expense red family, amber warning, blue info, warm/cool neutrals for background/surface/overlay/scrim. Semantic success/warning/danger/info tokens. Charts use 6–8 separable hues (luminance + direct labels, not color alone).
- **Theme mode:** LIGHT / DARK / SYSTEM (from settings). Status/nav bars edge-to-edge, correct contrast.
- **RTL:** `android:supportsRtl="true"`, root `CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl)`. All layouts mirror correctly; charts/numbers handled explicitly.
- **Typography:** Vazirmatn (Regular/Medium/Bold) bundled; Material3 type scale mapped to it. Persian digits in UI by default (toggle).
- **Components:** rounded modern cards (`SectionCard`), `AmountText` (animated number), `TransactionRow` (icon chip + title + category + Jalali date + signed amount + running balance), `EmptyState` (illustration icon + message + action), `LoadingState` (skeleton/spinner), `ErrorState` (message + retry), `ConfirmDialog`, snackbars with **Undo** for deletes.
- **Motion:** `animateContentSize`, `AnimatedVisibility`, tab crossfade, balance count-up animation, list item enter animations, FAB extend/shrink. Subtle, not noisy.
- **States:** every screen implements Loading / Empty / Content / Error. Empty states are encouraging and guide the first action (e.g. «هنوز تراکنشی ثبت نکردی» + «ثبت اولین تراکنش»).
- **Mobile-first**, single-column, comfortable touch targets (≥48dp), accessible contrast, content descriptions in Persian.

## 9. Navigation & Screens

`NavigationBar` (Material3) with **5 tabs**: داشبورد، تاریخچه، گزارش‌ها، دسته‌بندی‌ها، تنظیمات. Separate stacked route **AddEdit** (`add_edit?transactionId={id}`), reached from Dashboard FAB (add) and History (edit). Back handling correct; selected tab preserved across config changes.

### 9.1 Dashboard
- Big balance card (animated current balance, currency unit).
- Two cards: current-month income (green) / expense (red).
- "Change vs last month" indicator (amount + direction + %).
- Summary chart: grouped bars income vs expense over last 6 Jalali months (custom Canvas).
- Recent transactions (last 8) with «مشاهده همه» → History.
- **FAB** «ثبت تراکنش» → AddEdit.
- Empty: guide to add first transaction / set initial balance.

### 9.2 AddEdit Transaction
- Segmented type toggle: **درآمد / هزینه** (drives category list + color accent).
- Amount field (numeric keyboard, live formatted, Persian digits), required > 0.
- Title field, required non-blank.
- Category picker (filtered by type; icon + color chips; «دسته جدید» shortcut → category editor).
- **Jalali date picker** (custom Compose dialog: month navigation + day grid, weekday headers شنبه…جمعه, correct offset; defaults to today).
- Optional note (multiline).
- Save → insert/update via repository; inline validation errors; success → navigate back + snackbar. Edit mode pre-fills and updates `updatedAt`.

### 9.3 History
- Grouped by **Jalali day**, with **month** section headers; sticky headers.
- Search by title (debounced), filter chips: type (all/income/expense), category (multi/single), **Jalali date range** picker.
- Each row: amount + **running balance effect**; tap → edit; swipe/menu → delete with **Undo** snackbar.
- Filtered summary footer (count, Σincome, Σexpense, net).
- Empty (no results vs no data) distinct messages.

### 9.4 Reports
- Jalali **month selector** (prev/next + label) scoping month-based charts.
- Charts (custom Canvas): monthly expense bars (last 6–12 months), monthly income bars/line, **donut** category share (selected month), balance trend line.
- Metric cards: current-vs-previous month expense (Δ% + abs), top expense category, daily average expense, total expense of selected month.
- Per-category: purchase count + amount (list/bars).
- **Diversity** comparison: distinct categories used per month (bars).
- All computed from real data; empty state when no data for range.

### 9.5 Categories
- Two sections (هزینه / درآمد); each item: color dot + icon + name + usage count.
- Add / Edit / Delete. Editor: name, type, **IconPicker** (curated Material icons grid), **ColorPicker** (palette swatches).
- Delete: confirm; reassign affected transactions to the type's fallback «سایر»/«سایر درآمد» (never orphan a transaction). Fallback categories themselves cannot be deleted.
- Seeded defaults present on first run.

### 9.6 Settings
- Theme: روشن / تاریک / سیستم (segmented).
- Currency unit: تومان / ریال / custom text.
- Persian digits toggle.
- **Initial balance** editor (Long) with explanation of the formula.
- Manage categories (→ Categories).
- **Backup:** «خروجی JSON کامل» (SAF create), «خروجی CSV» (SAF create), «بازیابی از JSON» (SAF open + confirm full replace).
- About: app name `پولم‌کو؟!`, version, local-only privacy note.

## 10. Backup / Export / Restore

- **JSON backup** (`kotlinx.serialization`): `{ schemaVersion, exportedAt, settings, categories[], transactions[] }`. Written via `ACTION_CREATE_DOCUMENT` (`application/json`), filename `poolamko-backup-<jalali-date>.json`.
- **CSV export**: transactions with headers (id, type, amount, title, category, jalaliDate, timestamp, note), UTF-8 **with BOM** for Excel Persian compatibility. Via `ACTION_CREATE_DOCUMENT` (`text/csv`).
- **Restore**: `ACTION_OPEN_DOCUMENT` → parse JSON → validate `schemaVersion` → confirm dialog («همه‌ی داده‌های فعلی جایگزین می‌شود») → replace all tables in a single Room `@Transaction`. On parse/validation error: clear Persian error message, no partial write.
- All file IO through `ContentResolver` streams (no broad storage permissions). Errors surfaced as UiState/snackbar.

## 11. Error / Empty / Loading Handling

- Repository wraps DB/file IO; failures map to `UiState.Error(message, retry)` or snackbar. No silent catches.
- Validation at boundaries (amount, title, category, backup parse). Trust internal code.
- Loading: skeleton/spinner while first Flow emission pending. Empty: distinct «no data yet» vs «no results for filter».
- Deletes are reversible via Undo (re-insert) for transactions; category delete uses reassignment + confirm.

## 12. Testing Strategy

- **Unit tests (`testDebugUnitTest`, JVM, no device):**
  - `JalaliDate` conversion anchors, leap years, month lengths, month ranges, formatting.
  - `MoneyFormatter` formatting/parsing, Persian digits, separators, invalid input.
  - `BalanceCalculator` current/running/month-net/previous-month-end (incl. empty, income-only, expense-only).
  - `ReportCalculator` shares, top category, counts, daily average, diversity, current-vs-previous.
- **Room/Repository:** in-memory DB tests via Robolectric if it integrates cleanly; otherwise DAO tests as `androidTest` (instrumented) and keep JVM unit tests for pure logic. (Decided at setup; JVM unit tests are the guaranteed gate.)
- **Build gate:** `gradlew assembleDebug` must succeed; `gradlew testDebugUnitTest` must pass.

## 13. Build & Verification Plan (environment)

1. **Portable JDK 21** (Temurin) downloaded/extracted to a local `tools/` dir; point Gradle via `org.gradle.java.home` (no system env changes).
2. **Android SDK**: download `commandline-tools` win zip → `tools/android-sdk/cmdline-tools/latest`; `sdkmanager --licenses` (accept) then install `platform-tools`, `platforms;android-35`, `build-tools;35.0.0`. Set `sdk.dir` in `local.properties`.
3. **Font**: fetch Vazirmatn TTFs (Regular/Medium/Bold, OFL) into `app/src/main/res/font/`. Fallback documented if fetch fails.
4. Scaffold full project (Gradle wrapper 8.11.1, AGP 8.7.3, Kotlin 2.0.21, all deps).
5. `gradlew assembleDebug` (downloads Gradle + deps; first run is heavy). Fix compile errors iteratively.
6. `gradlew testDebugUnitTest`.
7. Report: APK path (`app/build/outputs/apk/debug/app-debug.apk`), build result, test result. Final install/run on the owner's device.

> Note: an emulator is not set up in this session; runtime UI verification on a device is the owner's step. The agent guarantees real compilation + passing logic tests, and complete (non-stub) implementation.

## 14. Acceptance Criteria

- App compiles to a debug APK via real Gradle build; JVM unit tests pass.
- All 6 screens implemented and reachable; bottom nav (5 tabs) + AddEdit route work.
- Add/edit/delete transactions genuinely persist in Room and survive app restart.
- Balance = initial + Σincome − Σexpense, exact (Long); running balance shown in history.
- Jalali dates everywhere; custom Jalali date picker; monthly grouping/reports use Jalali months.
- Categories: seeded defaults + create/edit/delete with icon/color; delete reassigns safely.
- Reports: every listed metric/chart computed from real data; no fabricated data.
- Settings: theme, currency unit, Persian digits, initial balance all functional.
- Backup JSON + CSV export and JSON restore work via SAF; restore is atomic.
- Full RTL + Persian UI; Vazirmatn font; dark/light/system themes; Material You on API 31+.
- Loading/Empty/Error states on every screen; deletes have Undo.
- No runtime network; data local and permanent.

## 15. Out of Scope (future)

Cloud sync, multi-currency conversion, recurring transactions, budgets/goals, widgets, biometric lock, OCR receipt import. (Not built now; architecture leaves room.)