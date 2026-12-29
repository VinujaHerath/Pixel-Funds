# Pixel Budget App Design System (`DESIGN.md`)

**Pixel Budget App** (`com.folio.app`, `v0.0.9`) is an offline-first personal budgeting, multi-wallet, and subscription-tracking Android app built for `120Hz` Pixel displays using Jetpack Compose and Material 3 Expressive (`1.5.0-rc01`).

---

## 1. Visual Direction & Craft Principles

- **Soft Lavender + Crisp Bordered Cards + Pixel M3 Expressive**: Combines an airy, high-readability Soft Lavender budgeting aesthetic with tactile Pixel-native Material 3 Expressive touches — zero visual clutter, clear `1.dp` hairline card boundaries, and subtle physical motion.
- **Signature Layout Pattern**: Root hero screens (`Home`, `Budgets`, `Bills`) use a full-bleed Soft Lavender gradient header transitioning smoothly into a curved overlapping white sheet (`28.dp` top corners). Below, surfaces rely on crisp white cards framed by `1.dp` hairline borders (`#E7E5F0` light / `#2E2B3E` dark), pastel semantic icon tiles, and Obsidian (`#16141F`) high-contrast CTAs.
- **Bottom Navigation Bar**: Full-width crisp surface with a `1.dp` top hairline border, 4 icon slots (`Home`, `Transactions`, `Statistics`, `Budgets`) backed by a springing **M3 Expressive tonal active capsule**, and a raised center Obsidian **`+`** button that shape-morphs from circle (`28.dp`) to tactile squircle (`15–17.dp`) on press or while the entry sheet is open.
- **Material You Adaptation**: Keeps the signature Soft Lavender identity by default. When **Dynamic Color** is toggled on in Settings, the hero gradient, card borders, and tinted cards adapt directly to the user's Android 12+ Pixel wallpaper.
- **Anti-Slop Restraint**: Zero decorative neon glows, watermarks, clipart icons, or tracked-out `ALL CAPS` micro-labels. Clean Sentence case throughout, tabular numerals (`tnum, lnum`), and grammar-aware counts (`pluralizeCount`).

---

## 2. App Icon & Brand Identity

- **Adaptive Launcher Icon** (`ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`):
  - **Background**: Soft Lavender to Deep Violet vertical tonal gradient (`#A696F2 → #7B67DC → #5B47C4`).
  - **Foreground**: Bold geometric `"P"` monogram constructed from two intersecting architectural planes inside Android's `66dp` safe zone — soft lavender-tint lower stem (`#DCD5FF`), luminous budget-counter loop with circular aperture (`#C6BBFF`), and crisp white plane intersection (`#FFFFFF`). Lower planes tuck `4dp` under the white anchor to eliminate subpixel seams.
  - **Themed Monochrome**: Unified `evenOdd` geometric `"P"` silhouette for Android 13+ Material You themed icons.
  - **Cold-Start Splash**: Seamless `#FF7B67DC` canvas hosting the adaptive foreground.

---

## 3. Color System — Soft Lavender & Crisp Surface Hierarchy (`FolioColor.kt`)

### Core Brand & Surface Tokens

| Token | Light Mode | Dark Mode | Role |
| :--- | :--- | :--- | :--- |
| `primary` | `#5B47C4` | `#B8ACFF` | Active selections, filter chips, links |
| `onPrimary` | `#FFFFFF` | `#1B104E` | Foreground on primary |
| `primaryContainer` | `#EBE6FF` | `#3C2E85` | M3 Expressive nav capsule, selected wallet chips |
| `onPrimaryContainer` | `#22156B` | `#EFEAFF` | Text/icons inside primary containers |
| `heroGradientTop → Bottom` | `#A797F2 → #917EE6` | `#372C66 → #241D44` | Full-bleed hero header on Home, Budgets, Bills |
| `obsidianSurface` | `#16141F` | `#28243B` | Center `+` FAB, insight banner, primary CTAs, active segmented pill |
| `surface` | `#FFFFFF` | `#12111A` | Root app canvas & outlined cards |
| `cardBorder` | `#E7E5F0` | `#2E2B3E` | Crisp `1.dp` hairline border on cards & bottom nav top divider |
| `lavenderCardBg` | `#F3F1FC` | `#211E33` | Transactions summary banner, Statistics bar chart card, import preview card |
| `incomeTileBg / Icon` | `#E2F0FE / #2374C7` | `#172C40 / #7BC0FF` | Home `Income / Budget` pastel summary tile |
| `expenseTileBg / Icon` | `#FFE5E2 / #D94632` | `#3C1F20 / #FF8B7C` | Home `Expenses` pastel tile & Monthly bills icon badge |

### Semantic Budget Health Palette (`FolioTheme.semantic`)

| Health State | Light Accent / Container | Dark Accent / Container | Trigger |
| :--- | :--- | :--- | :--- |
| **Under budget / Paid / Income** | `#137A50` / `#E0F5EB` | `#57D69A` / `#163829` | Spend below threshold, settled bill, or income entry |
| **Approaching / Warning** | `#9C5900` / `#FFF1DC` | `#FFB857` / `#3E290F` | Spend ≥ alert threshold (`70%–85%`) or bill due soon |
| **Over budget / Past due** | `#C83A2B` / `#FFE5E2` | `#FF7D6E` / `#421F1D` | Spend ≥ `100%` or overdue unpaid bill |

All light and dark foreground/background pairs are verified at WCAG AA `>= 4.5:1` by `FolioPaletteContrastTest`.

---

## 4. Unified Typography Scale (`FolioTypography.kt`)

Every Material 3 Expressive slot (`displayLarge` through `labelSmall`, including regular and `*Emphasized` tokens) is mapped to **Google Sans** (`google-sans` display / `google-sans-text` body across weights `400–700`) so zero components fall back to Roboto.

| Role | Family | Size / Line Height | Weight | Tracking | Usage |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `FolioNumericStyles.heroBalance` | Google Sans | `46.sp / 50.sp` (scaled `42.sp` in hero) | Bold (`700`) | `-1.1.sp`, `tnum` | Rolling hero balance, entry amount stage |
| `displaySmall` | Google Sans | `32.sp / 38.sp` | Bold (`700`) | `-0.5.sp`, `tnum` | Onboarding & Tutorial featured metrics |
| `headlineMedium` / `*Emphasized` | Google Sans | `24.sp / 30.sp` | SemiBold / Bold | `-0.25.sp` | Tab headers (`Transactions`, `Statistics`, etc.) |
| `headlineSmall` / `*Emphasized` | Google Sans | `20–21.sp / 26–27.sp` | SemiBold / Bold | `-0.15.sp` | Modal bottom sheet headers |
| `titleLarge` | Google Sans | `19.sp / 25.sp` | SemiBold (`600`) | `0.sp` | Section headings (`Your money`, `Top budgets`, `By category`) |
| `titleMedium` | Google Sans Text | `16.sp / 22.sp` | SemiBold (`600`) | `0.sp` | Card titles, merchants, bill names |
| `titleSmall` | Google Sans Text | `14.sp / 20.sp` | SemiBold (`600`) | `0.05.sp` | Month pill label, group headers |
| `bodyMedium` / `bodySmall` | Google Sans Text | `13.5 / 12.sp` | Normal (`400`) | `0.1–0.15.sp` | Metadata, due dates, subtitles |
| `labelLarge` / `labelMedium` / `labelSmall` | Google Sans Text | `13.5 / 12 / 11.5.sp` | Medium / SemiBold | `0.1–0.2.sp` | Chips, buttons, pills, chart ticks |
| `FolioNumericStyles.bentoMetric` | Google Sans | `23.sp / 28.sp` | Bold (`700`) | `-0.4.sp`, `tnum` | Summary tiles, numpad digits |
| `FolioNumericStyles.cardAmount` | Google Sans Text | `16.sp / 22.sp` | SemiBold (`600`) | `0.sp`, `tnum` | Row amounts |
| `FolioNumericStyles.microMetric` | Google Sans Text | `12.sp / 16.sp` | SemiBold (`600`) | `0.1.sp`, `tnum` | Percentages, ratios, compact metrics |

---

## 5. Shape Geometry & Expressive Components

- **Overlapping Hero Sheet Cap**: `28.dp` top corners transitioning from the Soft Lavender hero into the white body canvas.
- **Bordered Cards & Tiles**: `20–22.dp` rest radius, morphing subtly to `14.dp` on press via `spatialSnappy`.
- **Connected Segmented Lists**: Budgets `"By category"` and Transactions day groups use `20.dp`/`18.dp` outer corners, `6.dp` inner corners, and compact seams (`2–3.dp`).
- **Cached Organic Polygon Badges**: `MaterialShapes` (`COOKIE_6`, `SOFT_BURST`, `FLOWER`, `DIAMOND`, `PUFFY_DIAMOND`, `ARCH`, `SUNNY`) normalized to `[0, 1]` and cached in `FolioPolygonPathCache`, drawn directly in `drawWithCache` with zero non-convex outline clipping.
- **Modal Bottom Sheets**: `28–36.dp` top corners.

---

## 6. 120Hz Motion, Choreography & Accessibility

- **Critically-Damped Springs (`FolioMotionTokens.kt`)**: `pressSpring` (`0.95f / 1150f`), `spatialSnappy` (`0.96f / 900f`), `spatialExpressive` (`0.94f / 480f`), `spatialBounds` (`0.94f / 460f`), `spatialGentle` (`0.96f / 300f`), with subtle `spatialBouncy` (`0.74f / 520f`) reserved for interactive badge morphs.
- **GPU-Only Active Indicators**: Statistics `Daily | Monthly` segmented bar uses `graphicsLayer { translationX }` for jitter-free 120Hz sliding.
- **Session-Once Stagger**: `FolioEntranceSession` runs a non-uniform entrance (`0, 35, 62, 82, 96 ms`) once per `(screen, YearMonth)` scope.
- **Large Font & Currency Safety**: Multi-column tile rows use `IntrinsicSize.Min` + `heightIn(min = ...)` so large system fonts expand cleanly without clipping; half-width currency values adapt font size by string length; trailing amounts enforce `softWrap = false`.
- **Reversible Agency & Haptics**: Adding/deleting expenses, logging recurring bills, and removing recurring items show an Undo banner (`ExpenseAddedBanner`); Settings exposes both Haptics and Reduced Motion toggles.
