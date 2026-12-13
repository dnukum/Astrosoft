# Scale-Aware Layout for Main Screen & Floating Dialogs (100%–200%)

*   **Author:** dnukum
*   **Status:** Approved (Review Resolved)
*   **Date:** 2026-12-05

--------------------------------------------------------------------------------

## Overview

`MyMuhurtaView` and `BalamCalendarPanel` now support `Options -> UI Scale` (`100%`–`200%`) using reusable scaling primitives in `UIUtil` (`app.astrosoft.ui.util.UIUtil`) and opt-in `Chart.setClampFontToChartBounds(boolean)`. However, the main horoscope workspace (`AstroSoft` + `HoroscopeDashboard`) is only partially scaled, and none of the 5 standalone Tier C floating dialogs (`PlanetDetailsDialog`, `HouseDetailsDialog`, `AshtavargaDialog`, `DasaTimelineDialog`, `TransitChartDialog`) apply `UIUtil` scaling.

This design specifies a **test-first** multi-scale verification suite (`MainAndFloatingUiScaleTest.java`) to measure clipping and off-screen overflow across `100%`, `150%`, and `200%` on `1280×800` and `1500×700` worst-case viewports (plus a `1920×1080` non-clamping check) before modifying layout code, followed by a two-pass rollout: Pass 1 (`AstroSoft` + `HoroscopeDashboard`, including `floatingNotesDialog`) and Pass 2 (the 5 standalone Tier C floating dialogs), while keeping `100%`-scale legacy geometry pixel-identical.

This document amends:
*   [spec/UI_ARCHITECTURE.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/UI_ARCHITECTURE.md) (§2, §3–§4, §5.4, & §6: documents usable-screen bounds clamping for Tier C floating palettes across `refreshChartFloatingDialogs()`, `UIUtil` simulated screen-bounds and table-row helpers, and `HoroscopeDashboard` `> 100%` wrapping/chart-clamping parity for the 13 legacy screens).

--------------------------------------------------------------------------------

## The Problem

At `150%`–`200%` UI Scale on `1280×800` and `1500×700` viewports:

1. **No multi-scale clipping or bounds test coverage:** `HoroscopeDashboardTest` uses dummy `JPanel` boxes, `LegacyScreensRegressionTest.renderOffscreen` only verifies `paint()` does not throw, and `FloatingDialogsLifecycleTest` only checks bounds preservation—none verify zero clipping or on-screen bounds at `150%`–`200%`.
2. **`HoroscopeDashboard` & `AstroSoft` partial scaling:** `HoroscopeDashboard` scales `LEFT_WIDTH` (`530`) via `UIUtil.scalePx`, but leaves `COLUMN_GAP` (`40`), `CHART_WIDTH` (`858`), `MIN_LEFT_HEIGHT` (`540`), and `controlsPanel` min width (`300`) unscaled, and sets `controlsPanel.setPreferredSize(scalePx(525), scalePx(28))` with a non-wrapping `FlowLayout`. `AstroSoft.createChartView()` already wraps `HoroscopeDashboard` inside `mainScrollPane`, yet hardcodes `418×365` Rasi/Navamsa charts, unscaled `contentWrapper` gaps/insets (`20, 15`, `25`), `ashtavargaWrapper` (`18px`), `mainSplitPane` (`1360`, `340`), and `floatingNotesDialog` (`380×520`).
3. **Unscaled floating dialogs overflow small screens at `200%`:** All 5 standalone Tier C dialogs (`PlanetDetailsDialog` `720×390`, `HouseDetailsDialog` `880×520`, `AshtavargaDialog` `924×468`, `DasaTimelineDialog` `740×440`, `TransitChartDialog` `380×395` / expanded `380×675`) lack `UIUtil` scaling. Linear `scaleDim` pushes `AshtavargaDialog` (`1848×936`), `HouseDetailsDialog` (`1760×1040`), and expanded `TransitChartDialog` (`1350px` tall) off `1280×800` and `1500×700` screens, and `refreshChartFloatingDialogs()` restores bounds via raw `setBounds(...)`.
4. **`JTable` row heights, `null` layouts, and button/strip caps clip interior text:** `RelativePlanetView` (`null` layout, `CARD_WIDTH=530`, `setBounds` for `title`, `resizeBtn`, `popoutBtn`, `contentCards`, `pillBar`, `ShadbalaBarPanel` metrics, `rowHeight=21`, `TableColumn.maxWidth` `140..185`), `HousePACView` (`stripPanel` `520×26`, `copyBtn`/`copyAllBtn` `84`/`88`, HTML `11px`/`10px`), `AshtavargaView` (`null` layout, `miniChartSize=196×162`, `gridPanelSize=858×380`, `PrastharaCardPanel`), `SingleDasaTimelinePanel` (`rowHeight=23`, fixed column widths), and `TransitChartDialog` (`rowHeight=20`, `buttonBar`/`updateButtonBar` max height `40`, `chartHolder` `318×318` max height) clip `150%`–`200%` English and Tamil text.

--------------------------------------------------------------------------------

## Goals

*   **Test-first Red → Green verification:** Create `MainAndFloatingUiScaleTest.java` covering `AstroSoft.createChartView()` (`HoroscopeDashboard`), `floatingNotesDialog`, and all 5 standalone Tier C floating dialogs across `100%`, `150%`, and `200%` on `1280×800` and `1500×700` (plus a `1920×1080` non-clamping check and `en`/`ta` locale checks) before modifying layout code.
*   **No text/control clipping or off-screen dialogs:** Assert zero truncated visible labels/buttons/checkboxes (outside horizontal scroll), `JTable` row/header heights `>=` rendered `FontMetrics` height + padding, non-scrollable children within parent bounds, and all floating dialogs clamped within `0.92` width × `0.90` height of usable screen bounds with `AS_NEEDED` `JScrollPane` fallbacks.
*   **Preserve `100%`-scale legacy parity:** Keep `100%`-scale geometry pixel-identical for `LegacyScreensRegressionTest` (all 13 legacy screens including `HoroscopeDashboard` #1 and `AshtavargaView` #6), `HoroscopeDashboardTest`, and `FloatingDialogsLifecycleTest`.

--------------------------------------------------------------------------------

## Non-Goals

*   Modifying the other 12 legacy screens (`VargaChartView`, full-screen `View.ASHTAVARGA_VIEW` beyond dialog-scoped grid scaling, `MuhurthaPanel`, etc.), modal dialogs (`MuhurtaConfigDialog`, `OptionDialog`), or other already-scaled views (`MyMuhurtaView`, `BalamCalendarPanel`).
*   Live hot-reloading of `Options -> UI Scale` without restart (`STARTUP_UI_SCALE` in `UIUtil` remains the session contract).

--------------------------------------------------------------------------------

## Resolved Design Decisions

*   **Staging (2 Focused Passes):** Write `MainAndFloatingUiScaleTest.java` (Red baseline) first, then implement Pass 1 (`AstroSoft` + `HoroscopeDashboard` + `floatingNotesDialog`) and Pass 2 (5 standalone Tier C floating dialogs).
*   **Screen-Bounds Clamping for Floating Dialogs:** Scale `DEFAULT_SIZE`/`MIN_SIZE` per-instance via `UIUtil.scaleDim`, clamp both outer dialog bounds (including `minimumSize`, `lastLocation`, and `refreshChartFloatingDialogs()`) to `0.92` width × `0.90` height of usable screen bounds, and wrap dialog interiors in `AS_NEEDED` `JScrollPane`s.
*   **`HoroscopeDashboard` Overflow at `150%–200%`:** Preserve `100%` geometry pixel-identical, rely on `AstroSoft`'s existing `mainScrollPane`, and gate `controlsPanel` `WrapFlowLayout` + `Chart.setClampFontToChartBounds(true)` on `UIUtil.getUiScalePercent() > 100`.
*   **Table Metrics Scaling:** Keep `UIUtil` simple with `scaleTableRowHeight(JTable, int baseRowHeight, int baseHeaderHeight)` (measuring actual cell/header renderer fonts when `> 100%`) and scale column `minWidth`/`preferredWidth`/`maxWidth` (`AUTO_RESIZE_OFF` when exceeding viewport) locally per view.

--------------------------------------------------------------------------------

## Critical User Journeys (CUJs)

### CUJ 1: Using the Main Horoscope Screen (`HoroscopeDashboard`) at `150%`–`200%`

*   **Given**: The user sets `Options -> UI Scale` to `150%` or `200%`, restarts Astrosoft on `1280×800`, `1500×700`, or `1920×1080`, and opens a birth chart in `HoroscopeDashboard` (`View.CHART_VIEW`).
*   **When**: `HoroscopeDashboard` lays out `controlsPanel`, `InfoView`, `RelativePlanetView`, `ShadBalaBarView`, Rasi/Navamsa `Chart`s, and `AshtavargaView` mini-charts (and toggles `Notes` in `mainSplitPane` or `floatingNotesDialog`).
*   **Then**: Visible checkboxes, buttons, labels, and table rows render without clipping; `controlsPanel` wraps onto additional rows without horizontal truncation; charts fit legibly down to the `8pt`/`7pt` floor via `Chart.setClampFontToChartBounds(true)`; and `mainScrollPane` scrolls without clipping child panels on `1280×800` or `1500×700`.

### CUJ 2: Opening Floating Palettes (`FloatingDialogsLifecycleTest` Set) at `150%`–`200%`

*   **Given**: The user is on `HoroscopeDashboard` at `150%` or `200%` UI Scale on `1280×800` or `1500×700` and opens any of `PlanetDetailsDialog`, `HouseDetailsDialog`, `AshtavargaDialog`, `DasaTimelineDialog`, or `TransitChartDialog` (collapsed or expanded).
*   **When**: Each dialog computes its initial or restored bounds (including across `refreshChartFloatingDialogs()`) and lays out its internal `JTable`s, `Chart`s, buttons, and HTML/text cards.
*   **Then**: Every dialog opens completely within `0.92` width × `0.90` height of usable screen bounds with title bar and controls reachable; table rows and headers fit rendered `FontMetrics` without vertical truncation; and `AS_NEEDED` `JScrollPane`s scroll overflowing content without clipping controls.

### CUJ 3: Preserving `100%` Scale & Legacy Contracts

*   **Given**: `Options -> UI Scale` is `100%` (default).
*   **When**: `HoroscopeDashboard`, all 13 legacy screens, and the 5 standalone floating dialogs render, and `ant test`, `run_legacy_regression.sh`, and `run_ui_smoke.sh` execute.
*   **Then**: `100%`-scale geometry remains pixel-identical and all existing regression suites pass unchanged.

--------------------------------------------------------------------------------

## Technical Plan (Architecture)

The architecture adds headless-safe usable screen clamping and `JTable` row/header scaling to `UIUtil`, then rolls out scale-aware layouts in two passes after establishing the `MainAndFloatingUiScaleTest.java` Red baseline.

```text
+-------------------------------------------------------------------+
|                     UIUtil (Shared Primitives)                    |
| - getUsableScreenBounds + withScreenBoundsOverrideForTest         |
| - clampDialogBounds (<= 0.92 W x 0.90 H + clamp minimumSize)      |
| - scaleTableRowHeight (cell & header renderer FontMetrics)        |
+---------------------------------+---------------------------------+
                                  |
         +------------------------+------------------------+
         |                                                 |
         v (Pass 1)                                        v (Pass 2)
+----------------------------------+     +-----------------------------------+
| AstroSoft + HoroscopeDashboard   |     | 5 Standalone Tier C Dialogs       |
| - scale COLUMN_GAP, CHART_WIDTH, |     | - PlanetDetails + RelativePlanet  |
|   MIN_LEFT_HEIGHT, createChart   |     | - HouseDetails + HousePACView     |
| - >100% controlsPanel WrapFlow   |     | - Ashtavarga + AshtavargaView     |
| - mainScrollPane + unfoldNotes   |     | - DasaTimeline + SingleDasaPanel  |
| - floatingNotesDialog clamped    |     | - TransitChartDialog + JScrollPane|
+----------------------------------+     +-----------------------------------+
```

### 1. Shared Primitives (`UIUtil`)
*   **Simulated & Usable Screen Bounds:**
    *   `getUsableScreenBounds(Component c)`: returns the simulated test bounds if `withScreenBoundsOverrideForTest(Rectangle)` is active; returns `1280×800` in headless mode; otherwise resolves `GraphicsConfiguration` from `c` (falling back to default screen device) and subtracts `Toolkit.getDefaultToolkit().getScreenInsets(gc)`.
    *   `public static AutoCloseable withScreenBoundsOverrideForTest(Rectangle bounds)`: isolates simulated screen bounds (`1280×800`, `1500×700`, `1920×1080`) for headless tests and restores the prior value on `close()`.
*   **Dialog Bounds & Minimum-Size Clamping:**
    *   `clampDialogBounds(Window dlg, Dimension desiredSize, Point savedLocation)`: clamps `desiredSize` and `dlg.getMinimumSize()` to `Math.min(..., (int) (usable.width * 0.92))` × `Math.min(..., (int) (usable.height * 0.90))`. When `savedLocation == null`, centers within `usable` (or clamps current owner-relative location); otherwise clamps `x`/`y` within `usable` and applies `dlg.setBounds(...)`.
*   **Table Row & Header Height Scaling:**
    *   `scaleTableRowHeight(JTable table, int baseRowHeight, int baseHeaderHeight)`: when `getUiScalePercent() > 100`, measures cell renderer font (falling back to `table.getFont()`) and header renderer font (falling back to `table.getTableHeader().getFont()`) via `FontMetrics`, setting `rowHeight = Math.max(scalePx(baseRowHeight), cellFm.getHeight() + scalePx(6))` and header height without locking `header.getPreferredSize().width`. At `100%`, preserves `baseRowHeight` / `baseHeaderHeight` untouched.
    *   *Double-scaling guard:* Do not pass `UIUtil.scaleFontSize(...)` into `UIUtil.getFont(...)` (which already scales by `getUiScalePercent()`); reserve `UIUtil.scaleFontSize(...)` strictly for raw HTML CSS `font-size` strings (e.g., `HousePACView`).

### 2. Pass 1: `AstroSoft` Host & `HoroscopeDashboard` (`CHART_VIEW`)
*   **`HoroscopeDashboard`:**
    *   Scale `COLUMN_GAP`, `CHART_WIDTH`, `MIN_LEFT_HEIGHT`, and `controlsPanel` min width (`300`) via `UIUtil.scalePx(...)`.
    *   When `UIUtil.getUiScalePercent() > 100`, clear `controlsPanel.setPreferredSize(null)` and `setMinimumSize(null)` (with unconstrained `maximumSize`), apply `UIUtil.createWrapFlowLayout(...)`, and revalidate `leftWrapper`/`HoroscopeDashboard` after layout.
*   **`AstroSoft`:**
    *   Keep existing `mainScrollPane` in `createChartView()` (no extra `home`-level `JScrollPane`). Scale `createChartView()` Rasi/Navamsa `Chart` size (`418×365` via `UIUtil.scaleDim`, enabling `Chart.setClampFontToChartBounds(true)` when `> 100%`), `ashtavargaWrapper` (`18px` gap), and `contentWrapper` `FlowLayout` gaps/border (`20, 15`, `EmptyBorder(0, 0, 0, 25)`).
    *   In `unfoldNotes()`, scale `1360` and `340` via `UIUtil.scalePx(...)` and clamp the `mainSplitPane` divider between `home` and `chartNotesPanel` minimums.
    *   Scale `floatingNotesDialog` (`380×520`) via `UIUtil.scaleDim` + `clampDialogBounds`, and route `refreshChartFloatingDialogs()` bounds restoration through `clampDialogBounds(...)`.

### 3. Pass 2: 5 Standalone Tier C Floating Dialogs & Embedded Views
*   **Shared Dialog Contract (all 5 dialogs):** Compute `DEFAULT_SIZE` and `MIN_SIZE` per-instance via `UIUtil.scaleDim(...)` (never pre-scaled in `static final` fields), wrap interior views in an `AS_NEEDED` `JScrollPane` (`VERTICAL_SCROLLBAR_AS_NEEDED`, `HORIZONTAL_SCROLLBAR_AS_NEEDED`) before `pack()` so clamped windows scroll cleanly, and call `UIUtil.clampDialogBounds(...)` (preserving `alwaysOnTop = false`).
*   **`PlanetDetailsDialog` + `RelativePlanetView`:**
    *   Scale `DEFAULT_SIZE` (`720×390`) / `MIN_SIZE` (`530×260`), `CARD_WIDTH` (`530`), `CARD_HEIGHT` (`232`), `DEFAULT_HOUSES_HEIGHT` (`380`), `setCardHeight` (`494`), `doLayout()` positions (`title`, `resizeBtn`, `popoutBtn`, `contentCards`, `pillBar`), and `ShadbalaBarPanel` metrics (`TRACK_X`, `PCT_WIDTH`, `ROW_HEIGHT`, `BAR_HEIGHT`, `420`) via `UIUtil.scalePx(...)`.
    *   In `buildUnifiedTablePanel`, scale column `minWidth`, `preferredWidth`, and `maxWidth` via `UIUtil.scalePx(...)` (with `AUTO_RESIZE_OFF` when total width exceeds viewport) and apply `UIUtil.scaleTableRowHeight(..., 21, 24)`.
*   **`HouseDetailsDialog` + `HousePACView`:**
    *   Scale `DEFAULT_SIZE` (`880×520`) / `MIN_SIZE` (`620×380`); in `HousePACView`, replace fixed `84`/`88` button widths and `520×26` `stripPanel` cap with `UIUtil.createWrapFlowLayout(...)` + `setPreferredSize(null)` and scaled padding; scale existing `JEditorPane` HTML CSS `font-size` and `min-height` via `UIUtil.scaleFontSize(...)` / `UIUtil.scalePx(...)`.
*   **`AshtavargaDialog` + `AshtavargaView`:**
    *   Scale `DEFAULT_SIZE` (`924×468`) / `MIN_SIZE` (`900×448`) clamped via `clampDialogBounds`; in `AshtavargaView.createAshtavargaGridPanel(...)` and `PrastharaCardPanel` (gated so `100%` legacy `View.ASHTAVARGA_VIEW` is unchanged), scale `miniChartSize` (`196×162`), `gridPanelSize` (`858×380`), `null`-layout coordinates (`infoSize`, `padX`, `padY`, `arc`, `paintComponent` dividers), and enable `Chart.setClampFontToChartBounds(true)` on mini-charts when `> 100%`.
*   **`DasaTimelineDialog` + `SingleDasaTimelinePanel`:**
    *   Scale `DEFAULT_SIZE` (`740×440`) / `MIN_SIZE` (`560×280`) and `SingleDasaTimelinePanel` preferred/min sizes; allow `createToolbar()` to wrap when narrow; scale column widths via `UIUtil.scalePx(...)` (`AUTO_RESIZE_OFF` when exceeding viewport) and apply `UIUtil.scaleTableRowHeight(..., 23, 24)`.
*   **`TransitChartDialog` (extending `AstrosoftDialog`):**
    *   Compute scaled `DLG_SIZE` (`380×395`) per-instance and re-apply `clampDialogBounds` + `setAlwaysOnTop(false)` after `super(...)`; wrap `contentPanel` in an `AS_NEEDED` `JScrollPane` unconditionally so both collapsed and `setExpanded(true)` (`360×600` / `380×675` scaled and clamped) scroll cleanly; scale `CHART_SIZE` (`300×300` with `setClampFontToChartBounds(true)` when `> 100%`), `chartHolder` `preferredSize` & `maximumSize` (`318×318`), `detailsScrollPane` (`345×228`), and remove `buttonBar`/`updateButtonBar` `maxHeight = 40`; scale `detailsTable` columns (`AUTO_RESIZE_OFF` when exceeding viewport) and call `UIUtil.scaleTableRowHeight(detailsTable, 20, 24)`.

--------------------------------------------------------------------------------

## Alternatives Considered

### Alternative A: Linear `UIUtil.scaleDim` Without a Test-First Baseline or Screen Clamping

*   **Pros:** Faster initial edits with no screen-bounds math or test harness.
*   **Cons:** Scaling `AshtavargaDialog` (`924×468`), `HouseDetailsDialog` (`880×520`), and expanded `TransitChartDialog` (`380×675`) linearly to `200%` pushes them off `1280×800` and `1500×700` screens; `RelativePlanetView` and `AshtavargaView` `null` layouts and `JTable` row heights still clip internally.
*   **Reason for Rejection:** Test-first multi-scale verification (`MainAndFloatingUiScaleTest.java`) and `clampDialogBounds(...)` (`<= 0.92 × 0.90` usable screen) with `AS_NEEDED` `JScrollPane` fallbacks are required before modifying layouts.

### Alternative B: Shrink `HoroscopeDashboard` Panels Below Readable Sizes Instead of Using `mainScrollPane`

*   **Pros:** Avoids scrollbars on `HoroscopeDashboard` at `150%`–`200%` on `1280×800`.
*   **Cons:** Fitting `530 + 40 + 858` (`1428px` base) side-by-side into `640` logical px (`1280` at `200%`) crushes `RelativePlanetView` tables and 12-house Ashtavarga mini-charts below legibility.
*   **Reason for Rejection:** Leveraging `AstroSoft`'s existing `mainScrollPane` + `> 100%` `controlsPanel` wrapping and `Chart.setClampFontToChartBounds(true)` preserves `100%` geometry while keeping `150%`–`200%` readable.

### Alternative C: Scatter Multi-Scale Assertions Across Existing Tests in One Big-Bang Pass

*   **Pros:** Avoids creating a dedicated test file and combines Pass 1 and Pass 2.
*   **Cons:** `HoroscopeDashboardTest` uses dummy `JPanel` boxes rather than real views, and mixing `AstroSoft`/`HoroscopeDashboard` changes with 5 dialog refactors makes regressions harder to isolate.
*   **Reason for Rejection:** A dedicated `MainAndFloatingUiScaleTest.java` paired with a 2-pass rollout keeps each change focused and verifiable.

--------------------------------------------------------------------------------

## Non-Functional Requirements

*   **13-Legacy-Screen Parity:** All `HoroscopeDashboard` wrapping/chart-clamping changes, `UIUtil.scaleTableRowHeight`, and `AshtavargaView` grid scaling are gated on `UIUtil.getUiScalePercent() > 100`, keeping `100%`-scale geometry pixel-identical for `LegacyScreensRegressionTest`, `HoroscopeDashboardTest`, and `FloatingDialogsLifecycleTest`.
*   **Headless Safety & Locale Compliance:** `UIUtil.getUsableScreenBounds(...)` never throws `HeadlessException` under `-Djava.awt.headless=true`; plain multi-line wrapping avoids ad-hoc `<html>` tags (`LocalizationAuditTest` and Tamil font compliance); `HousePACView` scales existing `JEditorPane` CSS `font-size` without adding new `<html>` labels; and `MainAndFloatingUiScaleTest.java` disposes all created frames/dialogs in `finally` blocks.

--------------------------------------------------------------------------------

## Detailed Implementation Plan

### Target Files to Create/Modify

#### 1. `src/app/astrosoft/ui/util/UIUtil.java` (Modify)
*   **Type / Scope:** Shared Swing UI utility.
*   **Rationale:** Provides headless-safe usable screen bounds, dialog bounds + minimum-size clamping, and `JTable` row/header height scaling.
*   **Proposed Changes:**
    *   Add `public static AutoCloseable withScreenBoundsOverrideForTest(Rectangle bounds)` restoring the previous override in `close()`.
    *   Add `public static Rectangle getUsableScreenBounds(Component c)`: returns simulated test bounds if set; `1280×800` when headless; otherwise resolves `GraphicsConfiguration` (from `c` or default screen device) minus `Toolkit.getDefaultToolkit().getScreenInsets(gc)`.
    *   Add `public static Rectangle clampDialogBounds(Window dlg, Dimension desiredSize, Point savedLocation)`: clamps `desiredSize` and `dlg.getMinimumSize()` to `0.92 × 0.90` of `usable`, centers on `usable` when `savedLocation == null` (or clamps owner-relative position), keeps `x`/`y` within `usable`, and calls `dlg.setBounds(...)`.
    *   Add `public static void scaleTableRowHeight(JTable table, int baseRowHeight, int baseHeaderHeight)`: when `getUiScalePercent() > 100`, measures cell renderer and header renderer `FontMetrics` to set `rowHeight` and header height without locking header width.

#### 2. `src/app/astrosoft/ui/test/MainAndFloatingUiScaleTest.java` (Create — Test-First Red Baseline)
*   **Type / Scope:** Headless multi-scale clipping and screen-bounds regression suite.
*   **Rationale:** Establishes a deterministic Red baseline across `100%`, `150%`, and `200%` on `1280×800` and `1500×700` (plus a `1920×1080` non-clamping check) in `en` and `ta` before modifying layout code.
*   **Proposed Changes:**
    *   Load `SampleHoroscopes.getMyHoroscope()`, manage `Language` + `UIUtil.syncLookAndFeelFonts()` in `try/finally`, and use named Java 21 `AutoCloseable` guards (`scaleGuard`, `boundsGuard`) with `SwingUtilities.invokeAndWait` and `finally { dispose(); }`.
    *   Exercise `AstroSoft.createChartView()` (`HoroscopeDashboard`), `floatingNotesDialog`, and all 5 standalone dialogs (`PlanetDetailsDialog`, `HouseDetailsDialog`, `AshtavargaDialog`, `DasaTimelineDialog`, `TransitChartDialog` collapsed + expanded).
    *   Assert after layout: (a) visible `JLabel`/`AbstractButton`/`JCheckBox` `preferredSize.width <= actualWidth` outside horizontal scroll, (b) `JTable` row/header heights `>=` rendered `FontMetrics` height (and horizontal scroll enabled if columns exceed viewport), (c) non-scrollable children inside parent bounds, and (d) floating dialog bounds within `0.92 × 0.90` of `usable` screen bounds.

#### 3. Pass 1 — `src/app/astrosoft/ui/view/HoroscopeDashboard.java` & `src/app/astrosoft/ui/AstroSoft.java` (Modify)
*   **Type / Scope:** Main horoscope screen (`View.CHART_VIEW`) and host frame.
*   **Rationale:** Fixes unscaled gaps/charts/divider offsets and enables `controlsPanel` wrapping at `> 100%` while preserving `100%` geometry and existing `mainScrollPane`.
*   **Proposed Changes:**
    *   `HoroscopeDashboard.java`: scale `COLUMN_GAP`, `CHART_WIDTH`, `MIN_LEFT_HEIGHT`, and `controlsPanel` min width via `UIUtil.scalePx(...)`; when `UIUtil.getUiScalePercent() > 100`, call `controlsPanel.setPreferredSize(null)` and `setMinimumSize(null)` with `UIUtil.createWrapFlowLayout(...)`, and revalidate `leftWrapper`/`HoroscopeDashboard`.
    *   `AstroSoft.java`: keep existing `mainScrollPane`; scale `createChartView()` `Chart` sizes (`418×365`), `ashtavargaWrapper` (`18px`), and `contentWrapper` gaps/border (`20, 15`, `25`); enable `Chart.setClampFontToChartBounds(true)` when `> 100%`; scale `unfoldNotes()` (`1360`, `340`) clamping divider against minimums; scale `floatingNotesDialog` (`380×520`) via `clampDialogBounds`; and route `refreshChartFloatingDialogs()` bounds restoration through `clampDialogBounds(...)`.

#### 4. Pass 2 — 5 Standalone Tier C Floating Dialogs & Embedded Views (Modify)
*   **Type / Scope:** Modeless floating palettes from `FloatingDialogsLifecycleTest`.
*   **Rationale:** Prevents dialogs from overflowing `1280×800` / `1500×700` screens at `200%` and fixes internal `JTable` row heights, `null` layouts, and button clipping.
*   **Proposed Changes:**
    *   `PlanetDetailsDialog.java` & `RelativePlanetView.java`: scale `DEFAULT_SIZE`/`MIN_SIZE` per-instance clamped via `clampDialogBounds` + `AS_NEEDED` `JScrollPane`; scale `CARD_WIDTH`/`CARD_HEIGHT`/`DEFAULT_HOUSES_HEIGHT`/`494`, `doLayout()` positions (`title`, `resizeBtn`, `popoutBtn`, `contentCards`, `pillBar`), and `ShadbalaBarPanel` metrics via `UIUtil.scalePx(...)`; scale column `minWidth`/`preferredWidth`/`maxWidth` (`AUTO_RESIZE_OFF` when exceeding viewport) and call `UIUtil.scaleTableRowHeight(..., 21, 24)`.
    *   `HouseDetailsDialog.java` & `HousePACView.java`: scale `DEFAULT_SIZE`/`MIN_SIZE` clamped via `clampDialogBounds` + `AS_NEEDED` `JScrollPane`; replace fixed `84`/`88` button widths and `520×26` `stripPanel` cap with `UIUtil.createWrapFlowLayout(...)`, `setPreferredSize(null)`, and scaled padding; scale HTML CSS `font-size` and `min-height`.
    *   `AshtavargaDialog.java` & `AshtavargaView.java`: scale `DEFAULT_SIZE`/`MIN_SIZE` clamped via `clampDialogBounds` + `AS_NEEDED` `JScrollPane`; when `> 100%` (preserving `100%` `View.ASHTAVARGA_VIEW`), scale `createAshtavargaGridPanel(...)` and `PrastharaCardPanel` (`miniChartSize`, `gridPanelSize`, `null`-layout coordinates, `paintComponent` dividers) and enable `Chart.setClampFontToChartBounds(true)`.
    *   `DasaTimelineDialog.java` & `SingleDasaTimelinePanel.java`: scale `DEFAULT_SIZE`/`MIN_SIZE` clamped via `clampDialogBounds` + `SingleDasaTimelinePanel` sizes; wrap `createToolbar()` when narrow; scale column widths (`AUTO_RESIZE_OFF` when exceeding viewport) and call `UIUtil.scaleTableRowHeight(..., 23, 24)`.
    *   `TransitChartDialog.java`: compute scaled `DLG_SIZE` per-instance and apply `clampDialogBounds` + `setAlwaysOnTop(false)` after `super(...)`; wrap `contentPanel` in an `AS_NEEDED` `JScrollPane` unconditionally so collapsed and `setExpanded(true)` scroll cleanly; scale `CHART_SIZE` (`setClampFontToChartBounds(true)` when `> 100%`), `chartHolder` `preferredSize`/`maximumSize`, and `detailsScrollPane`; remove `buttonBar`/`updateButtonBar` `maxHeight = 40`; scale `detailsTable` columns and call `UIUtil.scaleTableRowHeight(detailsTable, 20, 24)`.

#### 5. `spec/UI_ARCHITECTURE.md` & `src/app/astrosoft/ui/README.md` (Modify)
*   **Type / Scope:** Architecture specification and UI package README.
*   **Rationale:** Documents `UIUtil.getUsableScreenBounds`, `withScreenBoundsOverrideForTest`, `clampDialogBounds`, `scaleTableRowHeight`, Tier C usable-screen clamping across `refreshChartFloatingDialogs()`, and `HoroscopeDashboard` `> 100%` wrapping parity.

### Verification Plan

*   **Test-First Red Baseline:**
    *   `ant compile && ant test -Dtestcase=app.astrosoft.ui.test.MainAndFloatingUiScaleTest` (confirm expected failures before layout edits)
*   **After Pass 1 (`HoroscopeDashboard` + `AstroSoft`):**
    *   `ant test -Dtestcase=app.astrosoft.ui.test.MainAndFloatingUiScaleTest`
    *   `ant test -Dtestcase=app.astrosoft.ui.test.HoroscopeDashboardTest`
*   **After Pass 2 (5 Standalone Floating Dialogs) & Final Verification:**
    *   `ant test -Dtestcase=app.astrosoft.ui.test.MainAndFloatingUiScaleTest`
    *   `ant test -Dtestcase=app.astrosoft.ui.test.FloatingDialogsLifecycleTest`
    *   `ant test`
    *   `./.agents/skills/astrosoft-regression-guardian/scripts/run_legacy_regression.sh`
    *   `./.agents/skills/astrosoft-regression-guardian/scripts/run_ui_smoke.sh`

--------------------------------------------------------------------------------

*Drafted with EGM*
