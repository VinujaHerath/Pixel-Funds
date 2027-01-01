# Changelog

All notable updates to **Pixel Budget App** (`com.folio.app`) are recorded here.  
During active pre-release development, builds increment as `0.0.x` (`versionCode` increments with every update) until `1.0.0` is approved.

---

## [0.0.10] — `versionCode = 11` (2027-01-01)

### Changed
- **Streamlined 2-Step Onboarding & Opt-In Tour** (`OnboardingScreen.kt`, `FolioApp.kt`, `DashboardScreen.kt`, `DashboardViewModel.kt`):
  - Removed the passive welcome page so onboarding starts directly on **Currency & Theme** (`Step 1 of 2`) followed by **How should we begin?** (`Step 2 of 2`).
  - Made the 5-page interactive tutorial opt-in via a quiet, dismissible **Quick tour** card on Home (still replayable anytime from Settings) instead of gating the live dashboard.
  - Updated **Skip** to **Skip with defaults**, starting with a clean slate in the chosen currency and displaying a calm confirmation banner (`Using <code> · Change anytime in Settings`).
  - Added daily-pace anchoring (`~amount / day`) beneath the onboarding preview budget and clean-slate monthly budget slider.
  - Renamed `"Great for demos"` to `"Try with realistic data"` and added an **Import from another wallet** card (`CSV · ZIP · JSON`) directly on Onboarding Step 2; confirming an import lands straight on Home.
- **Type-Aware Expense Entry & Smart Defaults** (`ExpenseEntrySheet.kt`, `ExpenseEntryLogic.kt`):
  - Dynamic sheet header matching the active mode (`New/Edit expense`, `New/Edit income`, `New/Edit transfer`).
  - **Smart Defaults**: Remembers the last-used wallet and category (when not transferring) and shows up to 3 recent note/merchant suggestion pills while editing a note.
  - **Wallet Balance Anchoring**: Displays live wallet balances inside the `Wallet:` / `From:` / `To:` chips.
  - **Honest Live Impact Pill**: Shows `% of cap` and remaining/over amount for **Expense**, projected wallet balance for **Income**, and `From → To` projected balances for **Transfer**.

### Fixed
- Fixed `LiveBudgetImpactBadge` showing expense category budget impact even when logging **Income** or a **Transfer**.
- Prevented self-transfers (`From == To`) by auto-picking a distinct destination wallet and disabling save until two different wallets are selected.

### Tests
- Added 3 unit tests in `ExpenseEntryLogicTest` covering `isValidTransferAccounts`, `computeBudgetSharePercent`, and `recentNotesForCategory` (**44 tests across 9 suites**).

---

## [0.0.9] — `versionCode = 10` (2026-12-21)

### Added
- **Multi-Account Wallets** (`WalletModels.kt`, `WalletAccountEditorSheet.kt`): Track `Cash`, `Card`, `Bank`, `Savings`, and `Wallet` accounts with live balances calculated across all months (`starting balance + income − expenses ± transfers`).
- **Home Wallets Strip & Balance Modes**: Horizontal wallet strip under `Your money` (tap to edit or add a wallet); hero balance cycles between **Total wallet balance**, **Left to spend**, and **Spent this month**. Sky Blue tile switches to **Income** automatically when income entries exist in the month.
- **Expense, Income & Transfer Flows**: Added `Expense | Income | Transfer` switcher and wallet selector chips (`From` → `To`) in the quick-add sheet, plus matching filter pills, color-coded amounts, and account subtitles in Transactions.
- **Universal Importer** (`WalletDataImporter.kt`, `WalletImportSheet.kt`): Import `.pbbackup.zip` (`ledger.json`), native/backup `.json`, and RFC-4180 `.csv` files directly from **Settings → Demo & data**. Includes a live **Import Preview** sheet with **Replace** and **Merge** modes, exact `BigDecimal` minor-unit math, recurring rule paid-month inference, and CSV `Installment`/`Loan` note preservation.
- **Schema `v5` Persistence**: Upgraded `FolioStateSerializer` to backward-compatible schema `v5` storing accounts, transaction types, and account references.
- **Unit Tests**: Added `WalletDataImporterTest` (bringing the suite to **41/41 passing tests across 9 suites**).

### Repository & Privacy (`2026-12-29`)
- Initialized Git tracking on [VinujaHerath/Pixel-Funds](https://github.com/VinujaHerath/Pixel-Funds) with an Android `.gitignore` (excluding `local.properties`, `.gradle/`, `.kotlin/`, `build/`, `app/build/`, APKs, and keystores).
- Replaced personal sample entries in test fixtures and placeholders with generic synthetic data before pushing to the public repository.
- Added `README.md`, `CHANGELOG.md`, `AGENTS.md`, and refreshed `DESIGN.md` to match `v0.0.9`.

---

## [0.0.8] — `versionCode = 9` (2026-12-17)

### Changed
- **Material 3 Expressive Pixel Polish** (keeping the Soft Lavender visual language):
  - Added tonal active pill indicator behind the active bottom nav icon and circle-to-squircle shape morphing on the center obsidian `+` button.
  - Added rolling odometer hero balance digits, subtle press-morphing corner radii on Home tiles/cards, and cached `MaterialShapes` organic polygon icon badges.
  - Upgraded Budgets `"By category"` list to connected segmented cards (`20.dp` outer / `6.dp` inner corners, `3.dp` seam).
  - Upgraded Statistics `Daily | Monthly` switcher with a GPU-translated 120Hz spring sliding obsidian pill.
  - Made **Material You Dynamic Color** adapt the hero gradient, card borders, and tinted cards to the user's Pixel wallpaper when enabled in Settings.

---

## [0.0.7] — `versionCode = 8` (2026-12-17)

### Changed
- **Soft Lavender UI/UX Redesign** inspired by an airy, bordered mobile budgeting layout:
  - Switched palette to Soft Lavender (`#A797F2 → #917EE6`), Deep Violet (`#5B47C4`), Obsidian (`#16141F`), Sky Blue (`#E2F0FE`), Soft Peach (`#FFE5E2`), and crisp white surfaces with `1.dp` hairline borders (`#E7E5F0`) plus a tuned Dark Mode.
  - Rebuilt the bottom navigation bar into a crisp white bar with a `1.dp` top hairline, 4 icon slots, and a raised center circular obsidian `+` button.
  - Redesigned Home with a full-bleed Soft Lavender hero header overlapping a curved white sheet, `Your money` pastel tiles, dark `"Your insight is ready"` pill banner, outlined **Monthly bills** circular ring card, and outlined category cards.
  - Restyled Budgets (lavender `% used` ring hero + dashed violet `+ Add a category`), Bills (lavender `% paid` ring hero + bordered cards), Transactions (lavender spend summary + bordered day-group rows), and Statistics (multi-segment category donut chart + 2-column legend + paired vertical pill bars).
  - Harmonized the geometric `"P"` adaptive launcher icon and splash screen (`#FF7B67DC`) with the Soft Lavender → Deep Violet gradient.

---

## [0.0.6] — `versionCode = 7` (2026-12-17)

### Changed
- Replaced the legacy wallet launcher icon with a bold geometric `"P"` monogram adaptive icon (plus matching Android 13+ Material You monochrome silhouette).
- Iterated on fixed-slot bottom navigation and open-canvas homepage layout (superseded by the Soft Lavender bordered redesign in `v0.0.7`).

---

## [0.0.5] — `versionCode = 6` (2026-12-17)

### Changed
- Streamlined information density and copy across Home, Category Details, Budgets, Bills, Activity, Insights, Settings, Onboarding, and Tutorial for faster scannability.

---

## [0.0.4] — `versionCode = 5` (2026-12-16)

### Added & Changed
- Renamed the app to **Pixel Budget App** across launcher label, UI copy, Onboarding, Tutorial, and Settings.
- Added the full **Recurring & Subscriptions** feature (`RecurringModels.kt`, `RecurringScreen.kt`, `RecurringEditorSheet.kt`) with CRUD, billing cycles, pause/resume, one-tap bill logging with Undo, and JSON schema `v4` persistence.
- Unified all 30 Material 3 Expressive typography slots to **Google Sans** (`FolioTypography.kt`).

---

## [0.0.3] — `versionCode = 4` (2026-12-16)

### Added & Changed
- Completed the design polish audit: unified tab header, critically damped 120Hz springs, session-once entrance choreography (`FolioEntranceSession`), live status/navigation bar contrast sync, currency-aware chart scaling, large-font-safe `IntrinsicSize.Min` rows, zero-recomposition numpad with boundary shake, and grammar-aware pluralization.
