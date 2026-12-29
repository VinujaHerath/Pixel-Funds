# Pixel Budget App Design System (`DESIGN.md`)

**Pixel Budget App** (`com.folio.app`) is an offline-first personal budgeting and subscription tracking Android application engineered for `120Hz` Pixel displays using Jetpack Compose and Material 3 Expressive (`1.4.0-alpha16`).

---

## 1. Visual Direction & Craft Principles

- **Unslop + Pixel-Native Open Canvas**: The Homepage breaks the generic boxed fintech template — the primary remaining balance and a precision live **day-of-month pace track** sit directly on the open `surface` canvas, followed by a hairline-framed inline telemetry strip (`Safe per day` | `Monthly bills`) and one calm tonal `Spending` sheet below.
- **Borderless Tonal Depth & Quiet Hairlines**: Separation relies on Material 3 tonal surface steps (`surface` → `surfaceContainerLow` → `surfaceContainerHigh`) and `8%`-alpha hairlines rather than heavy `1.dp` card borders.
- **Fixed-Slot Floating Navigation Dock**: `FolioFloatingNavDock` anchors 5 fixed-width slots (`Home`, `Budgets`, `Bills`, `Activity`, `Insights`) with a single GPU-translated spring sliding pill (`graphicsLayer { translationX }`) so icons never jitter sideways, paired with a circular `+` quick-add button.
- **One Chart + One List**: Insights leads with one interactive Spending Trend chart paired with a compact ranked category list (thin proportional bars) instead of competing charts and duplicate bento tiles.
- **Anti-Slop Restraint**:
  - Zero decorative radial glows, watermarks, neon blurs, clipart icons, or rainbow gradients.
  - Clean **Sentence case** across all eyebrow labels, section headings, badges, and buttons — never tracked-out `ALL CAPS` micro-labels.
  - Plain, direct copy with proper punctuation (`·`, `…`) and grammar-aware counts (`pluralizeCount`).

---

## 2. App Icon & Brand Identity

- **Adaptive Launcher Icon** (`ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`):
  - **Background**: Calm single-hue Mineral Jade vertical tonal ground (`#0E5A4E → #094239 → #062F28`).
  - **Foreground**: Bold geometric `"P"` monogram constructed from two intersecting architectural planes inside Android's `66dp` safe zone — soft porcelain-mint lower stem (`#BCECE0`), luminous mint budget-counter loop with circular aperture (`#44D6AF`), and crisp white additive-luminance plane intersection (`#F8FDFB`).
  - **Themed Monochrome**: Unified `evenOdd` geometric `"P"` silhouette for Android 13+ Material You home screen themed icons.
  - **Cold-Start Splash**: Seamless `#FF094239` canvas hosting the adaptive foreground.

---

## 3. Color System — Mineral Jade & Warm Surface Hierarchy

Built from HCT tonal palettes (`FolioColor.kt`) paired with optional Android 12+ Material You wallpaper dynamic colors (`dynamicLightColorScheme` / `dynamicDarkColorScheme`). Status and navigation bar icon contrast updates live in `FolioTheme.kt` for `System`, `Light`, and `Dark` theme modes.

### Core Brand & Surface Tokens

| Token | Light Mode | Dark Mode | Role |
| :--- | :--- | :--- | :--- |
| `primary` | `#0E6B58` | `#6CDAC0` | Primary CTAs, active selections, recurring logs |
| `onPrimary` | `#FFFFFF` | `#00382D` | Foreground on primary |
| `primaryContainer` | `#A4F2DF` | `#005142` | Selected nav pill, active filters, quick actions |
| `onPrimaryContainer` | `#002019` | `#A4F2DF` | Text/icons inside primary containers |
| `secondary` | `#3F655C` | `#A7CFC4` | Supporting actions, numpad backspace container |
| `tertiary` | `#3A627A` | `#A4CBE6` | Custom date & analytical accents |
| `surface` | `#F6FAF8` | `#0E1513` | Root app canvas |
| `surfaceContainerLowest` | `#FFFFFF` | `#090F0E` | Hero cards, active stages, floating nav dock |
| `surfaceContainerLow` | `#EFF5F2` | `#161D1B` | Category cards, recurring cards, bento tiles, modal sheets |
| `surfaceContainer` | `#E9F0EC` | `#1A2220` | Secondary stat pills |
| `surfaceContainerHigh` | `#E3EAE6` | `#242C2A` | Search bars, tonal icon buttons, inactive pills |
| `surfaceContainerHighest` | `#DCE4E0` | `#2F3735` | Progress tracks, dividers |

### Semantic Budget Health Palette (`FolioTheme.semantic`)

| Health State | Light Accent / Container | Dark Accent / Container | Trigger |
| :--- | :--- | :--- | :--- |
| **Under budget / Paid** | `#0F7A5A` / `#D3F7E8` | `#65DCB5` / `#093D2C` | Spend below alert threshold or settled bill |
| **Approaching / Due soon** | `#A85D00` / `#FFE4C4` | `#FFB963` / `#4A2800` | Spend ≥ alert threshold (`70%–85%`) or bill due within 3 days |
| **Over budget / Past due** | `#BA1A20` / `#FFDAD7` | `#FFB3AE` / `#561015` | Spend ≥ `100%` or overdue unpaid bill |

---

## 4. Unified Typography Scale (`FolioTypography.kt`)

Every Material 3 Expressive slot (`displayLarge` through `labelSmall`, including all regular and `*Emphasized` tokens such as `titleSmall`, `bodySmall`, and `labelSmallEmphasized`) is explicitly mapped to **Google Sans** (`google-sans` display / `google-sans-text` body across weights `400–700`) so zero components fall back to Roboto.

| Role | Font Family | Size / Line Height | Weight | Tracking | Usage |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `FolioNumericStyles.heroBalance` | Google Sans | `46.sp / 50.sp` | Bold (`700`) | `-1.1.sp`, `tnum` | Home balance, Recurring commitment, Expense amount stage |
| `displaySmall` | Google Sans | `32.sp / 38.sp` | Bold (`700`) | `-0.5.sp`, `tnum` | Onboarding & Tutorial featured metrics |
| `headlineMediumEmphasized` | Google Sans | `24.sp / 30.sp` | Bold (`700`) | `-0.25.sp` | Unified root `AppTabHeader` titles |
| `headlineSmallEmphasized` | Google Sans | `21.sp / 27.sp` | Bold (`700`) | `-0.15.sp` | Unified modal bottom sheet headers |
| `titleLarge` | Google Sans | `19.sp / 25.sp` | SemiBold (`600`) | `0.sp` | Unified in-screen section headers across all 5 tabs |
| `titleMedium` | Google Sans Text | `16.sp / 22.sp` | SemiBold (`600`) | `0.sp` | Card titles, merchants, recurring plan names |
| `titleSmall` | Google Sans Text | `14.sp / 20.sp` | SemiBold (`600`) | `0.05.sp` | Month pill label, date group headers, legend titles |
| `bodyMedium` | Google Sans Text | `13.5.sp / 19.sp` | Normal (`400`) | `0.1.sp` | Supporting metadata, due dates, subtitles |
| `bodySmall` | Google Sans Text | `12.sp / 17.sp` | Normal (`400`) | `0.15.sp` | Secondary captions & monthly equivalent hints |
| `labelLarge` | Google Sans Text | `13.5.sp / 18.sp` | SemiBold (`600`) | `0.1.sp` | Navigation dock labels, filter chips, button text |
| `labelMedium` | Google Sans Text | `12.sp / 16.sp` | SemiBold (`600`) | `0.15.sp` | Eyebrow labels, status pills, action pills |
| `labelSmall` | Google Sans Text | `11.5.sp / 15.sp` | Medium (`500`) | `0.2.sp` | Chart axis ticks, cycle suffixes (`/mo`, `/yr`) |
| `FolioNumericStyles.bentoMetric` | Google Sans | `23.sp / 28.sp` | Bold (`700`) | `-0.4.sp`, `tnum` | Bento tile figures, numpad digits |
| `FolioNumericStyles.cardAmount` | Google Sans Text | `16.sp / 22.sp` | SemiBold (`600`) | `0.sp`, `tnum` | Row amounts (aligned optically with `titleMedium`) |
| `FolioNumericStyles.microMetric` | Google Sans Text | `12.sp / 16.sp` | SemiBold (`600`) | `0.1.sp`, `tnum` | Percentages, counts, compact metrics |

---

## 5. Shape Geometry & Concentric Radii

- **Hero Squircle**: `32.dp` radius (`20–22.dp` padding).
- **Asymmetric Bento Pairs**: Primary tile `28.dp` paired with secondary diagonal tile (`28.dp / 16.dp`).
- **Cards & Settings Sections**: `26.dp` outer radius; nested confirmation banners inside `12.dp`-padded sections use concentric `14.dp` radius.
- **Modal Bottom Sheets**: `36.dp` top corners, `surfaceContainerLow`.
- **Cached Organic Polygon Badges**: `MaterialShapes` normalized to `[0, 1]` and cached in `FolioPolygonPathCache`, drawn directly in `Canvas` / `drawWithCache` with zero non-convex `Outline.Generic` clipping layers.

---

## 6. 120Hz Motion, Choreography & Accessibility

- **Critically-Damped Springs (`FolioMotionTokens.kt`)**: `pressSpring` (`0.95f / 1150f`), `spatialSnappy` (`0.96f / 900f`), `spatialExpressive` (`0.94f / 480f`), `spatialBounds` (`0.94f / 460f`), `spatialGentle` (`0.96f / 300f`), reserving subtle `spatialBouncy` (`0.74f / 520f`) strictly for interactive polygon badge morphs and nav icon accents.
- **Session-Once Stagger**: `FolioEntranceSession` plays a decelerating non-uniform entrance (`0, 35, 62, 82, 96 ms`) once per `(screen, YearMonth)` scope; returning to a tab or closing a category detail skips stagger and sweep replays.
- **Large Font & Currency Safety**: Multi-column bento rows use `Modifier.height(IntrinsicSize.Min)` + `heightIn(min = ...)` so Android `150%–200%` font scales expand smoothly without clipping; half-width currency tiles adapt font size by string length; user-entered titles enforce `TextOverflow.Ellipsis` while trailing currency figures enforce `softWrap = false`.
- **Reversible Agency**: Adding/deleting expenses, logging recurring bills into a month's budget, and removing recurring items all surface a polite live-region `ExpenseAddedBanner` with one-tap **Undo**.
