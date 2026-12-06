# Scale-Aware Layout for Options -> UI Scale (100%–200%)

*   **Author:** dnukum
*   **Status:** Approved (Review Resolved)
*   **Date:** 2026-12-05

--------------------------------------------------------------------------------

## Overview

Astrosoft provides an `Options -> UI Scale` setting (`100%`–`200%`) that scales application fonts through `UIUtil.scaleFontSize(int)`. However, many Swing containers, buttons, row heights, and split-pane geometry still use unscaled `100%` pixel constants. At `150%`–`200%`, controls clip text, panels starve neighboring views, and text-heavy details overflow.

This design establishes reusable scale-aware layout primitives directly in `UIUtil` (`app.astrosoft.ui.util.UIUtil`), paired with an opt-in font clamp on `Chart`, adopted first by `MyMuhurtaView` and `BalamCalendarPanel`. Other graduated views and the 13 legacy screens remain untouched in v1 and can adopt the same `UIUtil` primitives incrementally in follow-up milestones without altering their `100%`-scale behavior.

This document amends:
*   [spec/UI_ARCHITECTURE.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/UI_ARCHITECTURE.md) (§4: marks `Options -> UI Scale` as a restart-required exception via `STARTUP_UI_SCALE`, and §5.4: documents the new `UIUtil` primitives and opt-in `Chart` font clamp).
*   [spec/MY_MUHURTA_SCREEN.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/MY_MUHURTA_SCREEN.md) (§1.1–§1.2: clamps `leftColumn` width, adds vertical `JScrollPane`, adds `< 920` logical-px vertical reflow, scales charts dynamically with font clamping, and aligns `"Show Balam Calendar"` with `Math.max(chartWidth, buttonPrefWidth)`).
*   [spec/BALAM_CALENDAR_FILTER_SPEC.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/BALAM_CALENDAR_FILTER_SPEC.md) (§4.2: backs `Panchanga Details` with a `Scrollable` width-tracking panel and standardizes `Subha Hora Timings` on a 2-line `SliceListRenderer` layout).

## The Problem

At `150%`–`200%` UI Scale on `1280×800` and `1500×700` viewports:

1. **Unscaled button and row dimensions clip text:** Pill and action buttons (`Person 1`, `Person 2`, `Show Balam Calendar`, `Summarize`, `Edit Date/Time`, `< Prev Month`, `Next Month >`, `Update`), `TimeRibbonBar`, and `Panchanga Details` rows (`addGridRow`, `VerdictBanner`, and the `Muhurta Chart Check` card `chartCheckBox`) enforce fixed pixel widths or height caps that cannot fit `150%`–`200%` (or Tamil) text.
2. **`leftColumn` width explosion and vertical clipping (`MyMuhurtaView`):** `createTablePanel()` scales `leftColumn` linearly via `UIUtil.scalePx(KeyColWidth + ValueColWidth + 16)` (`832px` at `200%`), starving `flyoutHost` (`BorderLayout.CENTER` host for charts and the Balam flyout), while `computeEffectiveChartSize()` and `resizeChartViewport()` subtract unscaled column widths. Furthermore, `leftColumn` has no `JScrollPane`, pushing `Summarize` and `Edit Date/Time` off the bottom of the window.
3. **`JSplitPane` + `BoxLayout` wrapping failure (`BalamCalendarPanel`):** `BalamCalendarPanel` already uses a draggable horizontal `JSplitPane` (`bottomSplit`) with `rightScroll` (`HORIZONTAL_SCROLLBAR_NEVER`) for `Panchanga Details`. Because `inspectorContent` uses `BoxLayout.Y_AXIS` without implementing `Scrollable.getScrollableTracksViewportWidth() == true`, and several fields use single-line `JLabel`s with fixed `maxHeight` caps, text fails to wrap when `bottomSplit` is dragged or scaled.
4. **Chart-vs.-font collision (`MyMuhurtaView` & `Chart`):** `MyMuhurtaView` compacts Rasi charts down to `compactChartSize` (`272×200`) / `MIN_CHART_*` (`256×188`) when space is tight, while `Chart` renders 4×4 house text with `UIUtil.getFont(...)` (`200%`-scaled fonts), causing planet degrees and Lagna markers to clip inside house cells.
5. **Mid-session scale drift:** `AstrosoftMenuBar` prompts the user to restart after changing `Options -> UI Scale`, yet `UIUtil.getUiScalePercent()` reads the live preference immediately, creating mixed `100%`/`200%` layouts if panels are opened before restarting.

## Goals

*   **No text clipping across tested viewports and scales:** All buttons, labels, inspector rows, `TimeRibbonBar`, `Subha Hora Timings` rows, and `Panchanga Details` in `MyMuhurtaView` and `BalamCalendarPanel` fit without clipping at `100%`, `150%`, and `200%` UI Scale on `1280×800`, `1500×700`, and `1920×1080` logical viewports (down to the defined `8pt`/`7pt` readable chart font floor).
*   **Balanced viewport allocation & edge padding:** Cap `leftColumn` width relative to available window width, keep `Summarize` / `Edit Date/Time` accessible via a vertical-only `JScrollPane` on `summaryInspectorPanel`, enforce `12px` (scaled) horizontal edge padding on text panels (`10px` on list rows), and align `"Show Balam Calendar"` cleanly with `Math.max(chartWidth, buttonPrefWidth)`.
*   **True width-tracking wrap in `Panchanga Details`:** Make `inspectorContent` track `rightScroll` viewport width (`Scrollable`) and replace non-wrapping `JLabel`s and fixed row height caps with width-aware `UIUtil.createWrappingTextArea(...)` so dragging `bottomSplit` wraps text cleanly with vertical-only scrolling.
*   **Dynamic Rasi charts with font clamping:** Scale Rasi charts up to `UIUtil.scalePx(...)` on spacious monitors (`1920×1080`) and compact down to `256×188` on tight displays while clamping internal house and center-title fonts to the rendered cell bounds.
*   **Automated multi-scale verification:** Add headless layout assertions covering `MyMuhurtaView` and `BalamCalendarPanel` at `100%`, `150%`, and `200%` UI Scale alongside existing `astrosoft-regression-guardian` gates.

## Non-Goals

*   Migrating the 13 legacy screens (`HoroscopeDashboard`, `VargaChartView`, `AshtavargaView`, `MuhurthaPanel`, etc.), other graduated views, Tier C floating palettes, or `MyMuhurta` modal dialogs (`MuhurtaConfigDialog`, `MuhurtaProfileDialog`, `MuhurtaSummaryDialog`) in v1.
*   Implementing live hot-reloading of `Options -> UI Scale` across open windows without restart.
*   Altering `BalamCalendarPanel.buildDetailsHtml(...)` (retained for calculation/window tests) or replacing Swing HTML in rich-text cards (`Marana` warning, `Muhurta Chart Check`).

## Resolved Design Decisions

*   **Reusable Scaling API Shape:** Place common scaling, clamping, and `Scrollable` viewport-tracking helpers directly in `UIUtil` (`app.astrosoft.ui.util.UIUtil`); size buttons naturally by removing fixed `setPreferredSize` and applying `CompoundBorder` padding rather than adding a `sizeButton` wrapper.
*   **Chart Sizing & Font Coupling:** Scale charts dynamically up to `UIUtil.scalePx(...)` when space permits (no `1.35x` global cap) and add opt-in `Chart.setClampFontToChartBounds(boolean)` covering `buildSouthIndian()`, `NorthIndianChartCanvas`, and center `TitleLabel`/subtitle (`8pt` floor, stepping to `7pt` when `maxPlanets >= 5` in `< 60px` house cells).
*   **Startup Scale Snapshot:** Latch `STARTUP_UI_SCALE` once `AstroSoft.getPreferences() != null` and provide `public static AutoCloseable withUiScaleOverrideForTest(int pct)` which restores the previous override and re-syncs `UIManager` fonts on `close()`.
*   **`Subha Hora Timings` Row Layout:** Standardize `SliceListRenderer` on a single consistent 2-line layout at all scales (`timeLabel` + `metaLabel` on line 1, `statusPill` on line 2, `10px` scaled horizontal padding, `FontMetrics`-derived `setFixedCellHeight`).
*   **Logical-Width Reflow:** Keep the `< 920` logical-px vertical reflow (`NORTH` + `CENTER`) with bounded `leftColumn` height (`<= 34%` of `availH`) and proportional `BalamCalendarPanel` minimum height (`<= 45%` of `availH`).
*   **Edge Padding:** Enforce `12px` (scaled) left/right padding inside `summaryInspectorPanel`, `Panchanga Details` (`inspectorContent`), and `VerdictBanner`, and `10px` (scaled) left/right padding inside `SliceListRenderer`.

## Critical User Journeys (CUJs)

### CUJ 1: Inspecting Muhurta Charts & Summary at 150%–200% UI Scale

*   **Given**: The user sets `Options -> UI Scale` to `150%` or `200%`, restarts Astrosoft on a `1280×800`, `1500×700`, or `1920×1080` logical display, and opens a `.muh` chart in `MyMuhurtaView` with `Person 1` and `Person 2` attached.
*   **When**: `MyMuhurtaView` lays out `leftColumn` (`summaryInspectorPanel` + `actionRow`), the `Person 1`/`Person 2` pill buttons, `"Show Balam Calendar"`, and the 3 Rasi charts (`Muhurta Rasi`, `Person 1 Rasi`, `Person 2 Rasi`).
*   **Then**: No button text or inspector label is clipped; text has clean horizontal padding away from panel edges; `leftColumn` stays within its bounded share with a vertical scrollbar so `Summarize` and `Edit Date/Time` remain visible; and all 3 Rasi charts render legible house/planet text without colliding or crushing `flyoutHost`.

### CUJ 2: Reviewing Balam Calendar & Panchanga Details at 150%–200% UI Scale

*   **Given**: The user is in `MyMuhurtaView` at `150%` or `200%` UI Scale and clicks `"Show Balam Calendar"`.
*   **When**: `BalamCalendarPanel` opens with the month calendar (`splitPane`), `TimeRibbonBar`, `Subha Hora Timings` (`sliceList`), and `Panchanga Details` (`bottomSplit` / `rightScroll`), and the user drags `bottomSplit` narrower or wider.
*   **Then**: Navigation buttons (`< Prev Month`, `Next Month >`, `Update`), `TimeRibbonBar` tick labels, and 2-line `Subha Hora Timings` rows render without clipping; `Panchanga Details` wraps cleanly to the current `rightScroll` viewport width with vertical-only scrolling, edge padding, and zero horizontal scrollbars.

### CUJ 3: Preserving 100% Scale & 13 Legacy Screens

*   **Given**: `Options -> UI Scale` is `100%` (default), or the user opens any of the 13 legacy screens (`HoroscopeDashboard`, `VargaChartView`, `AshtavargaView`, `MuhurthaPanel`, etc.).
*   **When**: The views render and `ant test`, `run_legacy_regression.sh`, and `run_ui_smoke.sh` execute.
*   **Then**: All 13 legacy screens preserve their exact `100%` geometry and pass `LegacyScreensRegressionTest` unchanged, and `MyMuhurtaView` / `BalamCalendarPanel` render cleanly at `100%`.

--------------------------------------------------------------------------------

## Technical Plan (Architecture)

The architecture centralizes scale-aware primitives in `UIUtil`, adds an opt-in bounds-aware font clamp on `Chart` / `NorthIndianChartCanvas`, and updates `MyMuhurtaView` and `BalamCalendarPanel` to use natural button sizing, viewport-clamped splits, edge padding, and width-tracking scrollable panels.

```text
                +-------------------------------------+
                |        UIUtil (Common Layer)        |
                | - STARTUP_UI_SCALE + test guard     |
                | - scaleDim / getFontAtScale         |
                | - isTightLogicalWidth               |
                | - createViewportTrackingPanel /     |
                |   createViewportTrackingBoxPanel    |
                +------------------+------------------+
                                   |
         +-------------------------+-------------------------+
         |                         |                         |
         v                         v                         v
+------------------+     +--------------------+     +--------------------+
| Chart (Opt-in)   |     |   MyMuhurtaView    |     | BalamCalendarPanel |
| - clampFontTo    |     | - clamped WEST or  |     | - Box-tracking     |
|   ChartBounds    |     |   bounded NORTH    |     |   Panchanga panel  |
| - South + North  |     | - dynamic charts + |     | - wrapping text &  |
|   + center title |     |   vertical scroll  |     |   2-line Hora rows |
+------------------+     +--------------------+     +--------------------+
```

### 1. Common Reusable Scaling Primitives (`UIUtil`)
*   **Startup Scale Snapshot & Test Isolation:** Latch `STARTUP_UI_SCALE` once `AstroSoft.getPreferences() != null` so `UIUtil.getUiScalePercent()` stays consistent for the session without prematurely locking `100%` before preferences initialize. Add `public static AutoCloseable withUiScaleOverrideForTest(int pct)` which sets the test override, re-syncs `UIManager` fonts, and restores the prior override + `UIManager` fonts in `close()`.
*   **Geometry & Font Helpers:**
    *   `scaleDim(int w, int h)` and `scaleDim(Dimension d)`: returns `new Dimension(scalePx(w), scalePx(h))`.
    *   `getFontAtScale(int style, int baseSize, double scaleFactor)`: derives the active UI font scaled by `scaleFactor` directly (bypassing `scaleFontSize`'s global percentage) so `Chart` can clamp fonts to compact boxes.
    *   `isTightLogicalWidth(int viewportWidthPx, int thresholdLogicalPx)`: returns `viewportWidthPx > 0 && (viewportWidthPx / getUiScaleFactor()) < thresholdLogicalPx`.
*   **Viewport-Tracking Containers (No Edge-Hugging Text):**
    *   `createViewportTrackingPanel(LayoutManager layout, int padTop, int padLeft, int padBottom, int padRight)`: returns a `JPanel` implementing `javax.swing.Scrollable` (`getScrollableTracksViewportWidth() == true`, `getScrollableTracksViewportHeight() == false`) with `EmptyBorder(scalePx(padTop), scalePx(padLeft), scalePx(padBottom), scalePx(padRight))`.
    *   `createViewportTrackingBoxPanel(int axis, int padTop, int padLeft, int padBottom, int padRight)`: constructs the same `Scrollable` panel first and then sets `new BoxLayout(panel, axis)` on it, avoiding `AWTError: BoxLayout can't be shared`.

### 2. Opt-In Font-to-Box Clamp (`Chart` & `NorthIndianChartCanvas`)
*   Add `setClampFontToChartBounds(boolean)` on `Chart` (default `false` so all 13 legacy screens remain pixel-identical).
*   When enabled:
    *   In `Chart.buildSouthIndian()`, compute `effectiveScale = Math.min(UIUtil.getUiScaleFactor(), Math.max(0.55, houseSize.height / 74.0))` (where `74.0` is `296 / 4` reference house height), derive house font via `UIUtil.getFontAtScale(...)` floored at `8pt` (`7pt` when `maxPlanets >= 5` and `houseSize.height < 60`), and apply the same clamped scale to the center `TitleLabel` and subtitle.
    *   In `Chart.buildNorthIndian()`, propagate `clampFontToChartBounds` and `effectiveScale` to `NorthIndianChartCanvas` so North Indian diamond/triangle labels also fit compact boxes at `150%`–`200%`.

### 3. `MyMuhurtaView` Scale-Aware Layout & Logical-Width Reflow
*   **`leftColumn` & `summaryInspectorPanel`:**
    *   Keep `enclosingBox` hugging its content with a 1px rounded-corner border and background following `Options -> Chart Themes` (`UIConsts.getChartTheme()`), plus ~`15px` (scaled) bottom padding below the last row (`Yama Kanda`); place `actionRow` (`Summarize`, `Edit Date/Time`) ~`10px` (scaled) directly below `enclosingBox` inside `contentStack` (`BorderLayout(0, scalePx(10))`), and mount `contentStack` in `BorderLayout.NORTH` of a transparent wrapper inside a borderless vertical-only `JScrollPane` (`HORIZONTAL_SCROLLBAR_NEVER`) in `leftColumn` (`BorderLayout.CENTER`). This prevents `enclosingBox` from stretching to the bottom of tall windows with empty whitespace while still scrolling cleanly when `150%`–`200%` fonts overflow vertically.
    *   Back `summaryInspectorPanel` with `UIUtil.createViewportTrackingBoxPanel(BoxLayout.Y_AXIS, 8, 12, 15, 12)` inside `enclosingBox`.
    *   In side-by-side mode (`WEST` + `CENTER`), set `leftColumn` width to `Math.min(UIUtil.scalePx(KeyColWidth + ValueColWidth + 16), (int) (availW * 0.36))` (never letting a min floor override `0.36 * availW`). Cap `kLbl` width to `Math.min(UIUtil.scalePx(128), (int) (leftColW * 0.38))`.
    *   Convert `addInspectorSection` (both multi-line and single-line `else` branches), `addEventMetaRow` (`vLbl`), and `sunRow` (`riseLbl` / `setLbl`) to use `UIUtil.createWrappingTextArea(...)` / stacked rows, and remove frozen `rowPanel.setMaximumSize` and `eventCard` `maxHeight + 16` caps.
*   **Logical-Width Reflow (`< 920` logical px):**
    *   When `UIUtil.isTightLogicalWidth(containerWidth, 920)`, move `leftColumn` from `BorderLayout.WEST` to `BorderLayout.NORTH` of `mainPanel` with full `availW` width and height bounded to `Math.min(UIUtil.scalePx(480), (int) (availH * 0.34))`; keep `flyoutHost` in `BorderLayout.CENTER` and pass `0` for `leftColumn` width in `computeEffectiveChartSize()` / `resizeChartViewport()`.
*   **Buttons, Toolbars, Charts & Splits:**
    *   Delete fixed `setPreferredSize` on `person1Btn`, `person2Btn`, `balamBtn`, `summarizeBtn`, and `editBtn` (explicitly calling `setPreferredSize(null)` on `ModernButton` instances `summarizeBtn` and `editBtn` to clear `ModernButton`'s constructor `86×30` size), applying scaled `EmptyBorder` padding preserved via `CompoundBorder`. Mount `createPeopleToolbar()` in `BorderLayout.WEST` of `toolbarHost` using a wrapping `FlowLayout` (`UIUtil.createWrapFlowLayout(...)`) so the `"Personal horoscopes"` box hugs `Person 1` and `Person 2` without stretching across the screen while still wrapping when narrow.
    *   Compute chart sizes dynamically in `computeEffectiveChartSize()` up to `UIUtil.scalePx(348×296)` on spacious displays and down to `MIN_CHART_*` (`256×188`) on tight displays, enabling `chart.setClampFontToChartBounds(true)`.
    *   Size `chartControls` width to `Math.max(chartSize.width, balamBtn.getPreferredSize().width)` and height from `balamBtn.getPreferredSize().height + UIUtil.scalePx(6)`. Share one overhead-height helper between `getPreferredTopSplitHeight()` and `computeEffectiveChartSize()`, and scale `createCenterSplitPane()` minimums (`UIUtil.scalePx(MIN_CHART_W + 20)`, `UIUtil.scaleDim(320, 180)`).

### 4. `BalamCalendarPanel` Scale-Aware Workbench
*   **`Panchanga Details` (`rightScroll` inside `bottomSplit`):**
    *   Back `inspectorContent` with `UIUtil.createViewportTrackingBoxPanel(BoxLayout.Y_AXIS, 8, 12, 8, 12)` (`Scrollable.getScrollableTracksViewportWidth() == true`) and re-measure wrapping rows against the current viewport width on `bottomSplit` drag/resize.
    *   Replace single-line `JLabel`s in `addGridRow`, `VerdictBanner`, `abhijitLabel`, and `brahmaLabel` with `UIUtil.createWrappingTextArea(...)`; remove fixed `24` / `30` / `90` `setMaximumSize` height caps (including the `Muhurta Chart Check` card `chartCheckBox`); scale `VerdictBanner` insets to `(scalePx(6), scalePx(26), scalePx(6), scalePx(12))` with its icon pinned to the first line's baseline.
    *   Keep `buildDetailsHtml(...)` and all public test accessors (`getFilterCombo()`, `getHideZeroRowsCheck()`, `getSliceList()`, `"Update"` button) unchanged.
*   **Controls, `TimeRibbonBar` & `Subha Hora Timings`:**
    *   Delete fixed `Dimension`s on `createNavButton` (`98×25`) and `updateButton` (`78×24`) and apply `CompoundBorder` scaled padding; allow `topPanel`, `ribbonHeader`, and `leftHeader` to wrap into two rows when container width is narrower than their combined preferred widths.
    *   Scale `setPreferredSize(UIUtil.scaleDim(800, 390))`, `setMinimumSize(new Dimension(Math.min(UIUtil.scalePx(400), (int)(availW * 0.5)), Math.min(UIUtil.scalePx(220), (int)(availH * 0.45))))`, `splitPane.setDividerLocation(UIUtil.scalePx(132))`, `leftScroll`/`rightScroll` minimums, and `BalamStarRenderer` star geometry.
    *   Compute `TimeRibbonBar` `BAR_H` and preferred height dynamically from `FontMetrics` + `UIUtil.scalePx(...)`.
    *   Standardize `SliceListRenderer` on a single 2-line layout at all scales (line 1: `timeLabel` + `metaLabel`, line 2: `statusPill`) with `EmptyBorder(4, scalePx(10), 4, scalePx(10))` and `FontMetrics`-derived `sliceList.setFixedCellHeight(...)`.

--------------------------------------------------------------------------------

## Alternatives Considered

### Alternative A: Linear Pixel Scaling Everywhere (`UIUtil.scalePx` on all fixed sizes)

*   **Pros:** Mechanical one-to-one replacement of existing pixel constants; minimal layout restructuring.
*   **Cons:** Multiplying `leftColumn` (`416px`) by `2.0x` produces an `832px` left inspector that starves `flyoutHost` on `1280px`–`1500px` displays; multiplying Rasi chart dimensions by `2.0x` crushes text panels; and fixed button widths can still clip Tamil labels whose character widths grow faster than English.
*   **Reason for Rejection:** Linear scaling without viewport clamping or content-driven button sizing breaks side-by-side usability on `1280×800` and `1500×700` viewports at `150%`–`200%`.

### Alternative B: Dedicated `UIScaleLayout` Companion Class (Separate from `UIUtil`)

*   **Pros:** Keeps `UIUtil` smaller and isolates new scale-aware helpers in a separate file.
*   **Cons:** Splits scaling APIs across two utility classes, forcing future screens—including legacy screens—to import and coordinate two utility classes for one concern.
*   **Reason for Rejection:** Placing the reusable scaling and viewport-tracking helpers directly in `UIUtil` keeps a single entry point for all current and future screens.

### Alternative C: Global `1.35x` `scaleChartPx` Cap Without Dynamic Sizing

*   **Pros:** Guarantees compact chart dimensions across all screens without viewport-aware sizing math.
*   **Cons:** Forces `1.35x` charts even on spacious `1920×1080` or `2560×1440` displays where users explicitly selected `200%` scale.
*   **Reason for Rejection:** Dynamic sizing up to `UIUtil.scalePx(...)` paired with `Chart.setClampFontToChartBounds(true)` preserves `200%` scale on large monitors while protecting tight viewports.

### Alternative D: Keep Side-by-Side Layout Only (No Logical-Width Reflow Breakpoint)

*   **Pros:** Single `BorderLayout` orientation across all window widths.
*   **Cons:** When logical viewport width (`viewportWidth / uiScaleFactor`) is narrow (`1280px @ 150% = 853`, `1500px @ 200% = 750`), a `WEST` `leftColumn` forces horizontal scrolling to view the 3rd Rasi chart.
*   **Reason for Rejection:** Adding a `< 920` logical-px vertical-stack breakpoint (`NORTH` + `CENTER`) lets all 3 compact Rasi charts and `BalamCalendarPanel` use full container width on tight viewports.

--------------------------------------------------------------------------------

## Non-Functional Requirements

*   **Backward Compatibility (13 Legacy Screens):** All `UIUtil` additions and `Chart.setClampFontToChartBounds(boolean)` are strictly opt-in; all 13 legacy screens preserve their exact `100%` geometry and pass `LegacyScreensRegressionTest` unchanged. `MyMuhurtaView` and `BalamCalendarPanel` preserve clean `100%` usability while adopting the 2-line `SliceListRenderer` and edge padding.
*   **Localization & Tamil Font Compliance:** Plain multi-line wrapping uses `UIUtil.createWrappingTextArea(...)` rather than `<html>` strings to avoid `LocalizationAuditTest` font hazards and `BoxLayout` height miscalculations.
*   **Startup Scale Consistency:** Snapshotting `STARTUP_UI_SCALE` in `UIUtil` (once `prefs != null`) prevents half-scaled UI state if a user changes `Options -> UI Scale` mid-session before restarting.

--------------------------------------------------------------------------------

## Detailed Implementation Plan

### Target Files to Create/Modify

#### 1. `src/app/astrosoft/ui/util/UIUtil.java` (Modify)
*   **Type / Scope:** Shared Swing UI utility (reusable across graduated and legacy screens).
*   **Rationale:** Centralizes startup scale snapshotting, test isolation, font-at-scale derivation, logical-width detection, and `Scrollable` viewport-tracking panels.
*   **Proposed Changes:**
    *   Latch `STARTUP_UI_SCALE` once `AstroSoft.getPreferences() != null` in `getUiScalePercent()`, and add `public static AutoCloseable withUiScaleOverrideForTest(int pct)` restoring the previous override and re-syncing `UIManager` fonts on `close()`.
    *   Add `public static Dimension scaleDim(int w, int h)` and `scaleDim(Dimension d)`.
    *   Add `public static Font getFontAtScale(int style, int baseSize, double scaleFactor)` computing font size from `Math.max(7, (int) Math.round(baseSize * scaleFactor))`.
    *   Add `public static boolean isTightLogicalWidth(int viewportWidthPx, int thresholdLogicalPx)` returning `viewportWidthPx > 0 && (viewportWidthPx / getUiScaleFactor()) < thresholdLogicalPx`.
    *   Add `public static JPanel createViewportTrackingPanel(LayoutManager layout, int padTop, int padLeft, int padBottom, int padRight)` and `public static JPanel createViewportTrackingBoxPanel(int axis, int padTop, int padLeft, int padBottom, int padRight)` returning `Scrollable` panels (`getScrollableTracksViewportWidth() == true`, `getScrollableTracksViewportHeight() == false`) with scaled `EmptyBorder` insets.

#### 2. `src/app/astrosoft/ui/comp/Chart.java` & `src/app/astrosoft/ui/comp/chart/NorthIndianChartCanvas.java` (Modify)
*   **Type / Scope:** Shared Rasi/Varga chart components.
*   **Rationale:** Prevents house planet/degree labels and center titles from clipping when `MyMuhurtaView` renders compact Rasi charts at `150%`–`200%`, while keeping all 13 legacy screens untouched by default.
*   **Proposed Changes:**
    *   Add `private boolean clampFontToChartBounds = false;` with `setClampFontToChartBounds(boolean)` on `Chart`.
    *   In `Chart.buildSouthIndian()`, when `clampFontToChartBounds` is `true`, compute `effectiveScale = Math.min(UIUtil.getUiScaleFactor(), Math.max(0.55, houseSize.height / 74.0))`, apply `UIUtil.getFontAtScale(...)` floored at `8pt` (`7pt` when `maxPlanets >= 5 && houseSize.height < 60`), and clamp center `TitleLabel` / subtitle fonts similarly.
    *   In `Chart.buildNorthIndian()`, propagate `clampFontToChartBounds` and `effectiveScale` to `NorthIndianChartCanvas` so its diamond/triangle house labels use the clamped scale.

#### 3. `src/app/astrosoft/ui/view/MyMuhurtaView.java` (Modify)
*   **Type / Scope:** Graduated Muhurta view.
*   **Rationale:** Fixes `leftColumn` width explosion and vertical clipping, eliminates button/toolbar clipping, couples dynamic Rasi chart sizing with `Chart` font clamping, and implements `< 920` logical-px vertical reflow.
*   **Proposed Changes:**
    *   In `createTablePanel()`: keep `enclosingBox` hugging its content (1px rounded-corner border and background following `UIConsts.getChartTheme()`, ~`15px` scaled bottom padding below `Yama Kanda`) with `actionRow` ~`10px` directly below it in `contentStack`, and mount `contentStack` in `BorderLayout.NORTH` of a transparent wrapper inside a borderless vertical-only `JScrollPane` (`HORIZONTAL_SCROLLBAR_NEVER`) in `leftColumn` (`BorderLayout.CENTER`); clamp side-by-side `leftColumn` width to `Math.min(UIUtil.scalePx(KeyColWidth + ValueColWidth + 16), (int) (availW * 0.36))` and `kLbl` width to `Math.min(UIUtil.scalePx(128), (int) (leftColW * 0.38))`.
    *   In `addInspectorSection(...)`, `addEventMetaRow(...)`, and `sunRow`: replace single-line `JLabel`s / `setLineWrap(false)` with `UIUtil.createWrappingTextArea(...)` / stacked rows, and remove frozen `rowPanel.setMaximumSize` and `eventCard` `maxHeight + 16` caps.
    *   Add `< 920` logical-px vertical reflow (`UIUtil.isTightLogicalWidth(containerWidth, 920)`): move `leftColumn` to `BorderLayout.NORTH` (bounded to `Math.min(UIUtil.scalePx(480), (int) (availH * 0.34))`) above `flyoutHost` in `CENTER`, passing `0` for `leftColumn` width in `computeEffectiveChartSize()` / `resizeChartViewport()`.
    *   Delete fixed `setPreferredSize` on `person1Btn`, `person2Btn`, `balamBtn`, `summarizeBtn`, and `editBtn` (explicitly calling `setPreferredSize(null)` on `ModernButton` instances `summarizeBtn` and `editBtn` to clear `ModernButton`'s constructor `86×30` size), using `CompoundBorder` scaled padding; mount `createPeopleToolbar()` in `BorderLayout.WEST` of `toolbarHost` with a wrapping `FlowLayout` (`UIUtil.createWrapFlowLayout(...)`) so the `"Personal horoscopes"` box hugs `Person 1` and `Person 2` without stretching across the screen while still wrapping when narrow.
    *   Scale charts dynamically up to `UIUtil.scalePx(348×296)` down to `MIN_CHART_*` (`256×188`) with `chart.setClampFontToChartBounds(true)`.
    *   Size `chartControls` to `Math.max(chartSize.width, balamBtn.getPreferredSize().width)` × `(balamBtn.getPreferredSize().height + UIUtil.scalePx(6))`; use `UIUtil.scalePx(12)` for `chartScrollPane` vertical padding; share one overhead-height helper between `getPreferredTopSplitHeight()` and `computeEffectiveChartSize()`; scale `createCenterSplitPane()` minimums.

#### 4. `src/app/astrosoft/ui/comp/BalamCalendarPanel.java` (Modify)
*   **Type / Scope:** Atomic Subha Hora & Panchanga workbench inside `MyMuhurtaView`.
*   **Rationale:** Fixes `Panchanga Details` horizontal/vertical clipping inside `bottomSplit`, button/toolbar clipping, `TimeRibbonBar` tick clipping, and `Subha Hora Timings` row collisions while adding horizontal edge padding.
*   **Proposed Changes:**
    *   Back `inspectorContent` with `UIUtil.createViewportTrackingBoxPanel(BoxLayout.Y_AXIS, 8, 12, 8, 12)` (`Scrollable`) and trigger width-aware row re-measurement on `bottomSplit` drag/resize.
    *   Replace single-line `JLabel`s in `addGridRow`, `VerdictBanner`, `abhijitLabel`, and `brahmaLabel` with `UIUtil.createWrappingTextArea(...)`; remove fixed `24` / `30` / `90` `setMaximumSize` caps (`chartCheckBox`); scale `VerdictBanner` insets to `(scalePx(6), scalePx(26), scalePx(6), scalePx(12))` with icon pinned to first-line baseline.
    *   Delete fixed `Dimension`s on `createNavButton` and `updateButton` (`CompoundBorder` scaled padding); allow `topPanel`, `ribbonHeader`, and `leftHeader` to wrap into 2 rows when narrow.
    *   Scale `setPreferredSize(UIUtil.scaleDim(800, 390))`, proportional `setMinimumSize` (`Math.min(scalePx(400), availW/2) × Math.min(scalePx(220), availH * 0.45)`), `splitPane.setDividerLocation(UIUtil.scalePx(132))`, `leftScroll`/`rightScroll` minimums, legend color swatches (`UIUtil.scaleDim(9, 9)`), and `BalamStarRenderer` star geometry.
    *   Compute `TimeRibbonBar` `BAR_H` and preferred height from `FontMetrics` + `UIUtil.scalePx(...)`.
    *   Standardize `SliceListRenderer` on a single 2-line layout at all scales (`EmptyBorder(4, scalePx(10), 4, scalePx(10))`) with `FontMetrics`-derived `sliceList.setFixedCellHeight(...)`.
    *   Preserve `buildDetailsHtml(...)` and all public test accessors unchanged.

#### 5. `src/app/astrosoft/core/test/MyMuhurtaUiScaleTest.java` (Create)
*   **Type / Scope:** Headless multi-scale Swing layout regression test.
*   **Rationale:** Verifies `MyMuhurtaView` and `BalamCalendarPanel` at `100%`, `150%`, and `200%` UI Scales on `1280×800`, `1500×700`, and `1920×1080` frames.
*   **Proposed Changes:**
    *   Use `try (AutoCloseable ignored = UIUtil.withUiScaleOverrideForTest(pct))` for `100`, `150`, and `200`.
    *   Load self-contained `.muh` / `.ash` fixtures from `tests/`, construct `MyMuhurtaView` + open `BalamCalendarPanel` in an offscreen `JFrame` (or sized container), call `setSize(...)`, `validate()`, and `doLayout()`, and locate components via `UIUtil` tree traversal.
    *   Assert button `preferredSize` fits within actual bounds, `inspectorContent` implements `Scrollable` with `getScrollableTracksViewportWidth() == true`, `< 920` logical-px vertical reflow triggers at `1280 @ 150%` and stays side-by-side at `1920 @ 200%`, and `BalamCalendarPanel` retains positive bounds.

#### 6. `spec/UI_ARCHITECTURE.md`, `spec/MY_MUHURTA_SCREEN.md`, `spec/BALAM_CALENDAR_FILTER_SPEC.md`, and `src/app/astrosoft/ui/README.md` (Modify)
*   **Type / Scope:** Architecture and screen specifications (single source of truth).
*   **Rationale:** Synchronizes owning specifications with the `UIUtil` reusable scaling primitives, `STARTUP_UI_SCALE` restart exception, opt-in `Chart` font clamp, `MyMuhurtaView` clamped/reflow layout, and `BalamCalendarPanel` `Scrollable` wrapping + 2-line `SliceListRenderer` contract.

### Verification Plan

*   **Compilation/Build:** `ant compile`
*   **Targeted Multi-Scale & Layout Tests:**
    *   `ant test -Dtestcase=app.astrosoft.core.test.MyMuhurtaUiScaleTest`
    *   `ant test -Dtestcase=app.astrosoft.core.test.MyMuhurtaTableLayoutTest`
    *   `ant test -Dtestcase=app.astrosoft.core.test.BalamWindowDetailsTest`
*   **Full Unit & Regression Suite:** `ant test`
*   **UI & Legacy Screen Gates:**
    *   `./.agents/skills/astrosoft-regression-guardian/scripts/run_legacy_regression.sh`
    *   `./.agents/skills/astrosoft-regression-guardian/scripts/run_ui_smoke.sh`

--------------------------------------------------------------------------------

*Drafted with EGM*
