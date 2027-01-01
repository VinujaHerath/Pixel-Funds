# Pixel Budget App

An **offline-first personal budgeting, multi-wallet, and subscription-tracking Android app** designed for Pixel phones with **Jetpack Compose**, **Material 3 Expressive**, and **120Hz** motion.

- **Package / Application ID:** `com.folio.app`
- **Current Version:** `v0.0.10` (`versionCode = 11`) — pre-1.0 active development
- **Platform:** Android 12+ (`minSdk = 31`, `targetSdk = 37`, `compileSdk = 37.1`)
- **Privacy:** 100% local-first — **no `INTERNET` permission**, no cloud accounts, no analytics, no ads

---

## Features

### Home Overview (`DashboardScreen`)
- **Soft Lavender Hero Header:** Full-bleed gradient header with frosted Settings button, month selector pill (prev/next arrows + multi-year calendar month picker highlighting months with entries), Bills shortcut with coral alert dot when unpaid bills remain, rolling odometer hero balance, and a frosted safe-daily-spend pace pill.
- **Cycleable Balance Display:** Tap the hero balance to switch between **Total wallet balance**, **Left to spend**, and **Spent this month**.
- **Your Money Tiles:** Sky Blue **Income / Budget** tile (automatically switches to Income when income exists in the month) and Soft Peach **Expenses** tile.
- **Wallets Strip:** Horizontal strip showing every active wallet/account (`Cash`, `Main Card`, etc.) with live computed balances — tap any wallet to edit its name, type, or starting balance, or tap `+ Wallet` to add a new one.
- **Insight Pill & Monthly Bills Ring Card:** One-tap obsidian `"Your insight is ready"` pill to jump to Statistics, plus a bordered **Monthly bills** card with a live circular `%` paid ring.
- **Top Budgets & Category Drill-Down:** Bordered category budget cards with cached `MaterialShapes` organic polygon badges, monthly share, progress bar, and highlighted `left` / `over` status. Tapping a card opens the shared-element `CategoryDetailOverlay`.

### Multi-Account Wallets & Transactions
- **Account Types:** `Cash`, `Card`, `Bank`, `Savings`, and `Wallet` with live balances calculated across all months (`starting balance + income − expenses + transfers in − transfers out`).
- **Quick-Add Sheet (`+`):** Centered protruding obsidian `+` button that shape-morphs from circle to squircle on press. Supports **`Expense | Income | Transfer`** modes with dynamic header titles, wallet chips with live balances (`From` → `To` with self-transfer guard), a type-aware live impact pill (`% of cap` for expenses, projected balances for income and transfers), smart last-used defaults, recent note/merchant suggestions, quick date picker, and a custom numpad with boundary-shake feedback.
- **Transactions Tab:** Search by merchant, note, or category; filter by **`All | Expenses | Income | Transfers`** or individual category; soft lavender spend summary; color-coded amounts (`+` green for income, `-` default for expense, `⇄` violet for transfer); and day-grouped swipe-to-delete rows with Undo.

### Budgets (`BudgetsScreen`)
- Soft Lavender hero with an animated **`% used`** circular ring, **Left to spend** summary, and remaining days badge.
- Warning chip showing how many categories are over budget (`N over`).
- **Material 3 Expressive connected segmented cards** (`20.dp` outer corners, `6.dp` inner corners) with per-category progress bars and one-tap editing, plus a dashed violet **`+ Add a category`** button.

### Recurring Bills & Subscriptions (`RecurringScreen`)
- Accessible from the Home header Bills shortcut (or the Budgets/Bills flow) with a matching Soft Lavender **`% paid`** ring hero (tap to toggle **Monthly / Yearly** totals).
- Filter pills (`All`, `Subscriptions`, `Bills`, `Paused`), relative due dates (`Due today`, `Due tomorrow`, `N days past due`), one-tap **Log** to record the bill into the month's budget (with Undo), and **Pause / Resume** management.

### Statistics (`InsightsScreen`)
- Smooth GPU-translated **`Daily | Monthly`** segmented bar.
- Multi-segment **Category Donut Chart** with a 2-column percentage legend (tap any legend row to filter Transactions by that category).
- Soft lavender **Budget & Spent** paired vertical pill-bar chart (or recent 7-day daily bars) with a concise monthly takeaway sentence.

### Settings, Onboarding, Tutorial & World Currencies
- **157 World Currencies:** Searchable currency picker covering symbol, code, display name, and region keywords, with currency-aware formatting and slider scaling.
- **Appearance & Pixel Craft:** `System / Light / Dark` themes, optional **Material You Dynamic Color** (adapts hero gradient, borders, and tinted cards to your Pixel wallpaper), Haptics toggle, and Reduced Motion override.
- **2-Step Onboarding & Opt-In Tour:** Fast 2-step setup (currency/theme with live daily-pace preview, then sample data / clean slate with daily-pace slider / import from CSV, ZIP, or JSON). Lands directly on Home with a quiet, dismissible **Quick tour** card and full replay anytime from Settings.
- **Sample Demo Data:** Toggle 3 months of demo data on or off without erasing user-entered transactions.
- **Budget Warning Threshold:** Customize when spending status shifts to amber (`70%`, `75%`, `80%`, `85%`).
- **Support:** Direct email/copy actions for `herathvinuja@gmail.com`.

---

## Import & Export (Backup Schema `v5`)

Open **Settings → Demo & data** to migrate or back up your ledger:

| Action | Supported Formats | What Gets Preserved |
| :--- | :--- | :--- |
| **Import CSV or backup ZIP** | `.pbbackup.zip`, `ledger.json`, native `.json`, `.csv` | Wallets/accounts (including initial balances from `.pbbackup.zip`), all months & categories (`EXPENSE` and `INCOME`), transactions (`EXPENSE`, `INCOME`, `TRANSFER`), currency, recurring rules (with paid months inferred), and CSV `Installment`/`Loan` tags. |
| **Export JSON backup** | Native JSON (`version: 5`) | Complete local snapshot: accounts, categories, transactions, recurring bills, currency, selected month, and preferences. |

Before importing, the **Import Preview sheet** shows exact transaction, month, category, wallet, and recurring rule counts and lets you choose:
- **Replace current data & import** — clean migration from another wallet app
- **Merge with existing data** — deduplicates accounts, months, categories, transactions, and recurring rules

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| Language & UI | Kotlin `2.4.21`, Jetpack Compose (`compose-bom 2026.09.00`) |
| Design System | Material 3 Expressive (`androidx.compose.material3 1.5.0-rc01`), `material-color-utilities 6.0.0`, Google Sans typography |
| Android Core | AGP `9.5.1`, `core-ktx 1.18.0`, `core-splashscreen 1.2.0`, `activity-compose 1.13.0`, `lifecycle 2.11.0`, `navigation-compose 2.10.2` |
| Persistence | Zero-dependency custom JSON serializer (`FolioStateSerializer`, schema `v5`) backed by local app storage (`FolioFileStore`) |
| Display & Motion | Edge-to-edge transparency, live system-bar contrast sync, highest-supported display refresh rate (`120Hz` on Pixel Pro), critically damped M3 Expressive springs |
| Testing | JUnit 4 (`4.13.2`) + `kotlinx-coroutines-test 1.11.0` (**44 tests across 9 suites**) |

---

## Project Structure

```text
app/src/main/java/com/folio/app/
├── MainActivity.kt                  # Splash, edge-to-edge, 120Hz refresh rate request
├── data/
│   ├── FolioFileStore.kt            # Local file persistence storage
│   ├── FolioStateSerializer.kt      # Schema v5 JSON encoder/decoder (backward compatible)
│   ├── SampleBudgetRepository.kt    # In-memory state store, CRUD, import merge/replace, demo data
│   └── WalletDataImporter.kt        # .pbbackup.zip, .json, and RFC-4180 .csv importer
├── domain/
│   ├── BudgetModels.kt              # Transactions, categories, monthly snapshots, health & pace
│   ├── ExpenseEntryLogic.kt         # Numpad input validation, note/date helpers
│   ├── FolioCurrency.kt             # 157 currencies + scale tiers
│   ├── InsightsCalculator.kt        # Filtering, grouping, daily series, category shares, MoM delta
│   ├── LkrFormatter.kt              # Multi-currency formatting (full, compact, signed deltas)
│   ├── RecurringModels.kt           # Bills, subscriptions, billing cycles, due-date summaries
│   └── WalletModels.kt              # Accounts, TransactionType, live balance computation
└── ui/
    ├── FolioApp.kt                  # Root navigation, onboarding/tutorial gate, modal sheets
    ├── FolioDestination.kt          # Tab route definitions
    ├── budgets/                     # Budgets screen & category limit editor sheet
    ├── components/                  # Bottom nav bar, header, month picker, wallet & budget sheets
    ├── dashboard/                   # Home screen, hero header, category breakdown, detail overlay, ViewModel
    ├── expense/                     # Quick-add sheet (Expense/Income/Transfer) & Undo banner
    ├── insights/                    # Statistics screen (donut chart & paired bar chart)
    ├── motion/                      # Springs, haptics, rolling currency, polygon badges, entrance scope
    ├── onboarding/                  # First-run setup screen
    ├── recurring/                   # Bills & subscriptions screen and editor sheet
    ├── settings/                    # Settings, currency picker, import preview sheet
    ├── theme/                       # Soft Lavender + Material You color system, typography, shapes
    ├── transactions/                # Searchable, filterable, swipe-to-delete transaction list
    └── tutorial/                    # Interactive replayable app walkthrough
```

See [DESIGN.md](DESIGN.md) for visual design tokens, typography scale, motion rules, and icon specifications, and [CHANGELOG.md](CHANGELOG.md) for release notes.

---

## Build, Test & Install

Prerequisites: **JDK 17+**, **Android SDK** (API 37 / `local.properties` pointing to your local SDK).

```powershell
# Run all unit tests (41 tests across 9 suites)
.\gradlew.bat testDebugUnitTest --no-daemon --console=plain

# Build R8-minified release APK
.\gradlew.bat assembleRelease --no-daemon --console=plain

# Install onto a connected Android device via ADB
adb install -r app\build\outputs\apk\release\app-release.apk
```

> Release builds in this workspace currently use debug signing (`signingConfigs.getByName("debug")`) for convenient local side-loading onto a Pixel device. Replace with your own release keystore (`key.properties`, already gitignored) before distributing on a store.

---

## Versioning & Workflow

- Active pre-release builds increment in `0.0.x` (`versionCode` increments by 1 each release) until `1.0.0` is approved.
- Every app update updates this `README.md` (when features change), [CHANGELOG.md](CHANGELOG.md), and [DESIGN.md](DESIGN.md) (when design tokens change), passes unit tests, and is pushed to `main`. See [AGENTS.md](AGENTS.md) for contributor/agent release rules.

---

## Support

Questions, bugs, or feedback: **herathvinuja@gmail.com**
