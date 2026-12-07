# PanchangView Transit Navigation & Chart Controls

*   **Author:** dnukum
*   **Status:** Proposed
*   **Date:** 2026-12-07

--------------------------------------------------------------------------------

## Overview

Redesign `PanchangView` (`src/app/astrosoft/ui/view/PanchangView.java`) to support Day, Month, and Year transit inspection (including mundane astrology) alongside daily Panchang lookup, while keeping the right-hand **Transit Chart** always visible without modal interruption:

1.  Remove the top toolbar (`createToolbarWrap`) and `Load Chart (.ash)...` control, reclaiming ~50–60px of vertical space.
2.  Move `Today` and `Edit...` into the `Current Date/Time` card header. `Edit...` opens a modal dialog for Date, Time, and view-local Place without mutating global `Options -> Place` preferences.
3.  Rename the right-hand chart card from `Rasi` to **`Transit Chart`** and attach a `Quick Step` footer inside the card with a 3-column row of `< value >` stepper pills (live day, month, year) and `Day`, `Month`, `Year` captions below each pill.

## The Problem

In the current `PanchangView` dashboard, date and time controls sit in a full-width toolbar at the top-left of the window (`Date`, `Time`, `Today`, `Load Chart (.ash)...`), far from the `Rasi` chart on the right. To step through planetary transits across days, months, or years, a user must repeatedly open the modal `DatePickerDialog`, select a new date, and close the dialog—breaking visual focus on the chart and slowing down transit analysis. Meanwhile, `Load Chart (.ash)...` in the top toolbar duplicates birth-chart loading that belongs in `HoroscopeDashboard` and confuses users who expect a natal overlay.

## Goals

*   **Single-Click Transit Stepping Near the Chart**: Provide `<` / `>` steppers for `Day`, `Month`, and `Year` directly inside the `Transit Chart` card footer so users can advance or rewind transits without leaving the chart.
*   **Unified Date, Time & Place Editing**: Consolidate `Today` and `Edit...` in the `Current Date/Time` card header, reusing existing Astrosoft picker dialogs (`MuhurtaConfigDialog` / `DatePickerDialog` / `TimePickerDialog` / `PlaceChooser`).
*   **View-Local Place Isolation**: Ensure `Place` changes made via `Edit...` apply only to the active `PanchangView` session (and across in-place `refreshActiveView()` rebuilds), never mutating global `Options -> Place` preferences, while fresh visits to `PanchangView` always start from global defaults.
*   **Theme & Scale Compliance**: Render all new and updated controls using `UIConsts.getChartTheme()`, `ModernButton`, and scale-aware layout rules for `100%` and `125%` UI scale per `spec/UI_ARCHITECTURE.md`. Use Tamil-safe font rendering (`UIUtil.getFont(...)`) for localized astrological data, while new and renamed `PanchangView` card chrome labels remain English-only (matching existing `PanchangView` card headers).

## Non-Goals

*   **Hour Slider / Continuous Scrubbing**: Continuous hour-by-hour scrubbing remains in `EphemerisView`; `PanchangView` relies on `Edit...` for exact time changes.
*   **Natal Chart Loading or Transit Overlay**: Loading `.ash` files (`Load Chart (.ash)...`) and overlaying natal + transit planets are out of scope for `PanchangView`.
*   **Cross-Session Persistence**: Stepping dates or changing `Place` in `PanchangView` is not persisted to disk or preferences across application restarts or view switches away from `PanchangView`.

## Critical User Journeys (CUJs)

### CUJ 1: Rapid Transit Stepping

*   **Given**: The user opens `View -> Panchang` (initial state: `Today (Live)`, global `Options -> Place`, `Transit Chart` on the right).
*   **When**: The user clicks `<` or `>` on the `Day`, `Month`, or `Year` pill in the `Quick Step` footer of `Transit Chart`.
*   **Then**: The active date advances or rewinds by 1 day, 1 month, or 1 year (`LocalDate.plusDays`, `plusMonths`, or `plusYears`, with `plusMonths`/`plusYears` clamping month-end and leap-year dates), preserves the anchor `LocalTime` in the active `Place`'s timezone, updates the pill's centered value, switches the `Current Date/Time` badge to `Custom`, and refreshes both `Transit Chart` and all Panchang cards.

### CUJ 2: Editing Date, Time, and View-Local Place

*   **Given**: The user is viewing `PanchangView`.
*   **When**: The user clicks `Edit...` in the `Current Date/Time` card header, changes Date, Time, and/or Place in the modal dialog, and confirms.
*   **Then**: `PanchangView` recalculates for the chosen Date, Time, and Place; `Current Date/Time`, `Quick Step` pill values, and `Transit Chart` update; and `AstroSoft.getPreferences().getPlace()` remains unchanged.

### CUJ 3: Returning to Today

*   **Given**: The user has stepped to a custom date or edited Date/Time/Place in `PanchangView`.
*   **When**: The user clicks `Today` in the `Current Date/Time` card header.
*   **Then**: Date and Time reset to live `now` (`Today (Live)` badge), `Quick Step` pills and `Transit Chart` update to the current instant, and any view-local `Place` selected in CUJ 2 is preserved.

### CUJ 4: Changing Display or Calculation Options In-Place

*   **Given**: The user has stepped to a custom date or selected a view-local `Place` on `PanchangView`.
*   **When**: The user changes `Language`, `Theme`, `Chart Style`, `Ayanamsa`, or `Rahu Node` from the `Options` menu while staying on `PanchangView`.
*   **Then**: `AstroSoft.refreshActiveView()` rebuilds `PanchangView` and restores `(Date instant, Place place, boolean isLive, boolean hasLocalPlaceOverride)` so the user does not lose their active transit state.

## Technical Plan (Architecture)

### 1. Screen Layout & Swing Container Hierarchy

Removing `createToolbarWrap` (`BorderLayout.NORTH`) leaves `createDashboardBody(theme)` as the sole child (`BorderLayout.CENTER`) of `PanchangView`. The two-column `GridBagLayout` inside the `JScrollPane` retains `LEFT_COL_WIDTH = 588`, `RIGHT_COL_WIDTH = 356`, and `COLUMN_GAP = 14` (all scaled via `UIUtil.scalePx(...)`).

```text
PanchangView (BorderLayout, bg = UIConsts.CANVAS_BACKGROUND, emptyBorder(10, 12, 10, 12))
└── BorderLayout.CENTER: JScrollPane (borderless)
    └── topAnchor (FlowLayout.LEFT, 0, 0)
        └── columns (GridBagLayout, 2 columns, gap = UIUtil.scalePx(14))
            ├── Col 0: leftCol (fixed width = UIUtil.scalePx(588), BoxLayout.Y_AXIS)
            │   ├── Current Date/Time Card (RoundedCard, arc = 12)
            │   │   ├── Header (BorderLayout)
            │   │   │   ├── WEST: [Title "Current Date/Time"] + [Badge "Today (Live)" | "Custom"]
            │   │   │   └── EAST: FlowLayout(RIGHT, 6, 0) -> [ModernButton "Today"] [ModernButton "Edit..."]
            │   │   └── Body: Date, Time Zone, Place, Day, Rasi rows (unchanged)
            │   ├── Panchanga Card (unchanged table & row heights)
            │   └── Bottom Row (GridLayout(1, 2, 10, 0)): Solar & Muhurtha | Timings
            └── Col 1: chartPanel (fixed width = UIUtil.scalePx(356), BorderLayout)
                └── BorderLayout.NORTH: Transit Chart Card (RoundedCard, arc = 12, BorderLayout)
                    ├── BorderLayout.NORTH: Header ("Transit Chart", 1px bottom border)
                    ├── BorderLayout.CENTER: chartContainer -> Chart(pan.getPlanetChartData(), scaleDim(326, 316))
                    └── BorderLayout.SOUTH: Quick Step Footer (top 1px divider, BoxLayout.Y_AXIS)
                        ├── "Quick Step" label (LEFT_ALIGNMENT, BOLD 12pt)
                        └── GridLayout(1, 3, UIUtil.scalePx(8), 0)
                            ├── Col 0: Pill [ < | dayVal   | > ] + centered "Day" caption below
                            ├── Col 1: Pill [ < | monthVal | > ] + centered "Month" caption below
                            └── Col 2: Pill [ < | yearVal  | > ] + centered "Year" caption below
```

### 2. Control Placement, Styling & Scale-Aware Sizing Contract

Implementing agents must follow these exact Swing and `spec/UI_ARCHITECTURE.md` rules instead of using hardcoded pixel dimensions:

| Component | Container & Placement | Style / Theme Binding | Scale & Sizing Rules (`100%` and `125%`) |
| :--- | :--- | :--- | :--- |
| **Card Surfaces** | `Current Date/Time`, `Transit Chart`, etc. | `theme.getBackground()`, `theme.getBorderColor()`, `CARD_ARC = 12` | Never hardcode theme hex colors (such as Pale Gold Mist); always query `UIConsts.getChartTheme()`. |
| **`Current Date/Time` Header** | `BorderLayout` (`WEST`: title + status badge; `EAST`: action buttons) | Title: `createCardHeaderLabel("Current Date/Time", theme)` (`UIUtil.getFont(Font.BOLD, 12)`, `theme.getPrimaryAccentColor()`); Badge: `UIUtil.getFont(Font.PLAIN, 11)`, `theme.getLabelColor()` | `BorderLayout` prevents `[Today] [Edit...]` from colliding with title/badge at `125%` scale or in Tamil. |
| **`Today` & `Edit...` Buttons** | `Current Date/Time` header `EAST` (`FlowLayout(RIGHT, 6, 0)`) | `ModernButton(..., ModernButton.Style.SECONDARY, theme.getPrimaryAccentColor())` | Gate any compact `setPreferredSize`/`setMinimumSize` strictly on `UIUtil.getUiScalePercent() <= 100`. Above `100%`, leave preferred/minimum size unset so `ModernButton` computes text-bounds floors. |
| **`Transit Chart` Title** | `createChartCard` `BorderLayout.NORTH` | `createCardHeaderLabel("Transit Chart", theme)` (replacing `"Rasi"`, `UIUtil.getFont(Font.BOLD, 12)`, `theme.getPrimaryAccentColor()`) | Keep `if (UIUtil.getUiScalePercent() > 100) c.setClampFontToChartBounds(true);` on `Chart`. |
| **`Quick Step` Footer** | `createChartCard` `BorderLayout.SOUTH` | Top matte border `theme.getBorderColor()`, empty padding `UIUtil.scalePx(8)` top/bottom | Use `GridLayout(1, 3, UIUtil.scalePx(8), 0)` so all 3 columns divide `RIGHT_COL_WIDTH` (`356` scaled) equally without hardcoded pill widths. |
| **Stepper Pill (`< value >`)** | Inside each `GridLayout(1, 3)` column (`BorderLayout` inside a `LineBorder(theme.getBorderColor(), 1)` panel) | `<` and `>` are `ModernButton("<" / ">", Style.SECONDARY, theme.getPrimaryAccentColor())`; center `JLabel` uses `UIUtil.getFont(Font.BOLD, 12)`, `SwingConstants.CENTER` (`d`, `MMM` with `Locale.US`, `yyyy`) | Explicitly call `setPreferredSize(null)` and `setMinimumSize(null)` on `<` and `>` with compact horizontal `Insets` (e.g., `UIUtil.scalePx(6)` left/right) to override `ModernButton`'s `86×30` constructor default so `ModernButton.applyScaleFloor` sizes arrows tightly at both `100%` and `125%`. |
| **Unit Captions (`Day`, `Month`, `Year`)** | Directly below each pill (`BorderLayout.SOUTH` of each column, centered) | Plain `JLabel`, `UIUtil.getFont(Font.PLAIN, 11)`, `theme.getLabelColor()` | Never use `<html>` in `JLabel`s for captions, badges, or pills (`spec/UI_ARCHITECTURE.md` §5.4). |

### 3. Date, Time & View-Local Place Editing (`MuhurtaConfigDialog` Reuse)

*   Clicking `Edit...` resolves the owner frame via `(AstroSoft) SwingUtilities.getWindowAncestor(this)` (guarded with `instanceof AstroSoft`, passing `null` in standalone tests) and opens `MuhurtaConfigDialog` (`app.astrosoft.ui.dlg.MuhurtaConfigDialog`) initialized with `pan.getDate().getTime()` and `activePlace`.
*   Add an overloaded constructor on `MuhurtaConfigDialog` accepting `String title`, calling `super(parent, title, DLG_SIZE);` (matching `AstrosoftDialog(AstroSoft, String, Dimension)`) and delegating existing constructors to it with `"New Muhurta"`, so `PanchangView` passes `"Edit Date, Time & Place"`.
*   `MuhurtaConfigDialog` already combines `selectedDate` + `selectedTime` in the chosen `Place`'s timezone via `MuhurtaDateTime.fromChooserValues(...)` and invokes `ConfigListener.configChanged(Date date, Date time, Place place)` with `(instant, instant, place)`. `PanchangView`'s listener updates `if (place != null)` (`activePlace = place; hasLocalPlaceOverride = !place.equals(AstroSoft.getPreferences().getPlace());`), updates `anchorLocalTime` from `date` in `activePlace`'s timezone, constructs `new Panchang(date, activePlace, true)`, sets `isLive = false`, and refreshes all cards and `Transit Chart`. `AstroSoft.getPreferences().getPlace()` is never mutated.

### 4. Stepper & State Lifecycle Semantics

*   **View State Fields**: `PanchangView` tracks `activePlace` (initialized from `pan.getPlace()`), `hasLocalPlaceOverride` (initially `false`), `isLive` (initially `true`), and `anchorLocalTime` (initialized from `pan.getDate()` in `activePlace`'s timezone, updated on `Today` and `Edit...`).
*   **`Quick Step` (`<` / `>`)**: Reads the current `LocalDate` in `activePlace.astrosoftTimeZone().getTimeZone().toZoneId()`, applies `plusDays(±1)`, `plusMonths(±1)`, or `plusYears(±1)`, resolves the instant via `ZonedDateTime.of(nextDate, anchorLocalTime, zoneId).toInstant()` -> `Date.from(...)` (so a single DST spring-forward gap day does not permanently shift `anchorLocalTime` for subsequent steps), constructs `new Panchang(instant, activePlace, true)`, sets `isLive = false`, and calls `refreshView()`.
*   **`Today`**: Resets Date and Time to `new Date()`, updates `anchorLocalTime`, constructs `new Panchang(now, activePlace, true)`, sets `isLive = true`, and **preserves `activePlace` and `hasLocalPlaceOverride`**.
*   **`reloadDefaultPlace()` (`Options -> Place` / `Options -> PanCalcTime`)**: Updates `activePlace` from `AstroSoft.getPreferences().getPlace()` **only when `!hasLocalPlaceOverride`**, and preserves `pan.getDate()` whenever `!isLive` (only using `new Date()` when `isLive == true`).
*   **Fresh Visits vs. `AstroSoft.refreshActiveView()` Rebuilds**:
    *   Fresh visits to `View -> Panchang` construct a new `PanchangView` from global `Options -> Place` and current `Date` (no cross-session memory).
    *   When `AstroSoft.refreshActiveView()` rebuilds `PanchangView` in place while the user is on the page (for `Language`, `Theme`, `Chart Style`, `Ayanamsa`, or `Rahu Node`), `AstroSoft` captures `(pv.getPanchang().getDate().getTime(), pv.getActivePlace(), pv.isLive(), pv.hasLocalPlaceOverride())` before `viewManager.showView(currentView)` and calls `restoreSessionState(...)` on the rebuilt `PanchangView`.

## Alternatives Considered

### Alternative A: Keep Top Toolbar + Add Steppers Below Chart

*   **Pros**: Retains the existing `Date` and `Time` picker buttons in the top bar without adding an `Edit...` button to `Current Date/Time`.
*   **Cons**: Splits date/time controls across opposite corners of the window (top-left toolbar vs. bottom-right chart) and consumes ~50–60px of vertical height across the full width.
*   **Reason for Rejection**: Keeping controls in two places increases pointer travel and wastes vertical space; consolidating `Today` and `Edit...` in `Current Date/Time` removes the top bar entirely.

### Alternative B: Include Ephemeris-Style Hour Slider Below Transit Chart

*   **Pros**: Allows continuous hour-by-hour scrubbing of Lagna and Moon position directly from `PanchangView`.
*   **Cons**: Recomputing full Panchanga, Sunrise/Sunset, Muhurtha, and Hora timings continuously during slider drags introduces either UI lag or split-state complexity (live chart vs. deferred Panchang cards), and consumes extra vertical height.
*   **Reason for Rejection**: Day, Month, and Year stepping covers the primary transit workflow without split-state behavior, and exact time edits remain available via `Edit...` (while `EphemerisView` retains the hour slider).

### Alternative C: Separate Controls Card Below Transit Chart

*   **Pros**: Isolates transit controls into their own rounded card below `Transit Chart` rather than modifying `createChartCard`.
*   **Cons**: Adds an extra card border and vertical gap (~20–80px taller depending on stacked vs. 3-column layout), loosening visual coupling between the `Transit Chart` and its steppers.
*   **Reason for Rejection**: Embedding `Quick Step` as a chart-attached footer inside `Transit Chart` gives tighter visual coupling and the smallest vertical footprint.

### Alternative D: Build a Custom `PanchangEditDialog`

*   **Pros**: Allows a bespoke layout tailored only to `PanchangView`.
*   **Cons**: Duplicates `DatePickerDialog`, `TimePickerDialog`, `PlaceChooser`, screen-bounds clamping, and unattended-test guards already implemented in `MuhurtaConfigDialog`.
*   **Reason for Rejection**: Reusing `MuhurtaConfigDialog` with a parameterized title avoids duplicate modal code until a concrete customization need arises.

--------------------------------------------------------------------------------

## Detailed Implementation Plan

### Target Files to Create/Modify

#### 1. `src/app/astrosoft/ui/dlg/MuhurtaConfigDialog.java` (Modify)

*   **Type / Scope**: Swing Modal Dialog (`AstrosoftDialog` subclass)
*   **Proposed Changes**:
    *   Add an overloaded constructor `public MuhurtaConfigDialog(AstroSoft parent, Date initDate, Date initTime, Place initPlace, ConfigListener listener, boolean autoShow, String title)` that calls `super(parent, title, DLG_SIZE);`, and delegate existing constructors to it with `"New Muhurta"`.

#### 2. `src/app/astrosoft/ui/view/PanchangView.java` (Modify)

*   **Type / Scope**: Swing View (`AstrosoftView` subclass)
*   **Proposed Changes**:
    *   **Remove Top Toolbar & `.ash` Loading**: Delete `createToolbarWrap`, `createToolbar`, `dateButton`, `timeButton`, `todayButton` (toolbar), `loadChartButton`, `contextLabel`, `loadBirthChart()`, `loadedBirthData`, `applyBirthChart(BirthData)`, `getLoadedBirthData()`, `restoreLoadedBirthData(BirthData)`, `syncPickerButtons()`, `openDatePicker()`, `openTimePicker()`, `applyDateAndTime(...)`, `switchToToday()`, `TIME_BTN_FMT`, and unused imports (`BirthData`, `Horoscope`, `FileOps`, `AstrosoftFileFilter`, `JOptionPane`, `DatePickerDialog`, `TimePickerDialog`, `OptionDialog`).
    *   **Widen `createCard` & Update `createDateTimeCard(theme)` Header**: Widen `createCard(JLabel, ...)` to `createCard(JComponent, ...)`. Replace the `Current Date/Time` header label with a `BorderLayout` panel: `WEST` holds `"Current Date/Time"` and status badge (`"Today (Live)"` / `"Custom"`); `EAST` holds `FlowLayout(FlowLayout.RIGHT, UIUtil.scalePx(6), 0)` with `Today` and `Edit...` (`ModernButton.Style.SECONDARY`, `theme.getPrimaryAccentColor()`, compact sizes gated on `UIUtil.getUiScalePercent() <= 100`).
    *   **Wire `Edit...` & `Today`**: `Edit...` resolves owner via `(AstroSoft) SwingUtilities.getWindowAncestor(this)` (`instanceof AstroSoft` guard) and opens `MuhurtaConfigDialog` titled `"Edit Date, Time & Place"` with `pan.getDate().getTime()` and `activePlace`. Its `ConfigListener` updates `activePlace` and `hasLocalPlaceOverride`, updates `anchorLocalTime`, constructs `new Panchang(date, activePlace, true)`, sets `isLive = false`, and calls `refreshView()`. `Today` resets to `new Date()`, updates `anchorLocalTime`, sets `isLive = true`, and preserves `activePlace` and `hasLocalPlaceOverride`.
    *   **Update `createChartCard(theme)` (`Transit Chart` + `Quick Step` Footer)**: Change title from `"Rasi"` to `"Transit Chart"`. Attach a `BorderLayout.SOUTH` footer (top 1px matte border `theme.getBorderColor()`) with `"Quick Step"` (`UIUtil.getFont(Font.BOLD, 12)`) above `GridLayout(1, 3, UIUtil.scalePx(8), 0)`. Each column has a `LineBorder(theme.getBorderColor(), 1)` pill (`BorderLayout` with `<` and `>` `ModernButton`s using `setPreferredSize(null)` / `setMinimumSize(null)` and compact horizontal `Insets`, plus centered `JLabel` formatted as `d`, `MMM` `Locale.US`, `yyyy`) above a centered `Day`, `Month`, or `Year` caption (`UIUtil.getFont(Font.PLAIN, 11)`, plain text, no `<html>`). Clicking `<` / `>` steps `LocalDate.plusDays(±1)` / `plusMonths(±1)` / `plusYears(±1)` via `ZonedDateTime.of(nextDate, anchorLocalTime, zoneId).toInstant()`, sets `isLive = false`, and refreshes `Transit Chart` and all Panchang cards.
    *   **State Lifecycle & Rebuild Hooks**: Update `reloadDefaultPlace()` to sync `activePlace` from preferences only when `!hasLocalPlaceOverride` and preserve `pan.getDate()` when `!isLive`. Expose `restoreSessionState(Date instant, Place place, boolean live, boolean localPlaceOverride)` and getters (`getActivePlace()`, `isLive()`, `hasLocalPlaceOverride()`).

#### 3. `src/app/astrosoft/ui/AstroSoft.java` (Modify)

*   **Type / Scope**: Main Application Frame & View Rebuild Dispatcher
*   **Proposed Changes**:
    *   In `refreshActiveView()` (`View.PANCHANG_VIEW` rebuild branch, lines 1571–1587), replace `pv.getLoadedBirthData()` / `restoreLoadedBirthData(...)` with capturing `(pv.getPanchang().getDate().getTime(), pv.getActivePlace(), pv.isLive(), pv.hasLocalPlaceOverride())` before `viewManager.showView(currentView)` and calling `restoreSessionState(...)` on the rebuilt `PanchangView`.

#### 4. `src/app/astrosoft/ui/test/PanchangChartAndTodayTest.java` (Modify)

*   **Type / Scope**: Headless Swing Unit & Regression Test
*   **Proposed Changes**:
    *   Remove obsolete assertions on `Load Chart (.ash)...`, toolbar `Nov 19, 2026` / `02:30 PM` buttons, `applyBirthChart(BirthData)`, `"Active: Chart — ..."`, `"Chart Details — ..."`, `"Active: Today (Live)"`, and `view.applyDateAndTime(...)`.
    *   Add deterministic headless tests for: (1) `Today` and `Edit...` presence and unclipped heights in `Current Date/Time` (adjusting `Today` height check to match compact `100%` sizing); (2) `Transit Chart` title and `Quick Step` `Day`/`Month`/`Year` `<` / `>` stepping including month-end/leap-year clamping, DST spring-forward gap stability, and `Chart` + `Panchanga` table updates; (3) view-local `Place` isolation from `AstroSoft.getPreferences().getPlace()` and `Today` preserving `activePlace`; (4) `100%` and `125%` UI scale layout/unclipped pill bounds checks via `UIUtil.withUiScaleOverrideForTest(...)`; and (5) existing `Panchanga` table row-height invariants.

#### 5. `spec/UI_ARCHITECTURE.md` (Modify)

*   **Type / Scope**: UI Architecture Specification
*   **Proposed Changes**:
    *   Update line 228 (`PanchangView` entry in Section 6) to remove the `.ash birth-chart instant Panchang` reference and reflect `Today`/`Edit...` + `Quick Step` transit navigation.

### Verification Plan

*   **Compilation/Build**: `ant compile`
*   **Targeted Unit Test**: `ant test -Dtestcase=app.astrosoft.ui.test.PanchangChartAndTodayTest`
*   **Full Regression Suite**: `ant test`
*   **UI Regression & Smoke Gates**: `./.agents/skills/astrosoft-regression-guardian/scripts/run_legacy_regression.sh` and `./.agents/skills/astrosoft-regression-guardian/scripts/run_ui_smoke.sh`

--------------------------------------------------------------------------------

*Drafted with EGM*
