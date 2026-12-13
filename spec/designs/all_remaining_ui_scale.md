# Scale-Aware Layout for All Remaining Screens & Dialogs (100%–200%)

*   **Author:** dnukum
*   **Status:** Approved (Review Resolved — 7/7 Goldfish CLEAN)
*   **Date:** 2026-12-05

--------------------------------------------------------------------------------

## Overview

Rollouts #1 and #2 migrated `MyMuhurtaView`, `BalamCalendarPanel`, `HoroscopeDashboard`, `AstroSoft`, and the 5 standalone Tier C floating dialogs to `Options -> UI Scale` (`100%`–`200%`). All remaining views in `src/app/astrosoft/ui/view/` and dialogs in `src/app/astrosoft/ui/dlg/` still rely on unscaled dimensions, unscaled table headers/columns, `AbsoluteLayout`, or fixed `ModernButton` sizes.

This design uses a **shared-first + test-first** rollout: update 7 shared UI base/wrapper classes (`AstrosoftView`, `AstrosoftTable`, `TitledTable`, `AstrosoftTabbedPane`, `AstrosoftDialog`, `ModernButton`, `AstrosoftViewContainer`) plus an `OptionDialog` test helper, run `AllRemainingScreensUiScaleTest.java` across `100%`, `150%`, and `200%` at `1280×800` and `1500×700` (`en` and `ta`), and then patch only the failing custom-layout outliers in Batch 3A (Views) and Batch 3B (Dialogs) while preserving unchanged `100%` component bounds and layout geometry.

This document amends:
*   [spec/UI_ARCHITECTURE.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/UI_ARCHITECTURE.md) (§2, §5.4, & §6: clarifies Tier B encompasses both `AstrosoftDialog` and modal `JDialog` subclasses, extends `UIUtil.clampDialogBounds` + pinned action-bar `AS_NEEDED` `JScrollPane` wrapping to Tier B modal dialogs, adds `UIUtil.scalePx(...)` to §5.4 primitives, documents `ModernButton` `> 100%` text-bounds floor, `AstrosoftViewContainer` `> 100%` scroll fallback, and print/export scale isolation). *(Headless/unattended `setVisible` test guards remain governed by `AGENTS.md`.)*

--------------------------------------------------------------------------------

## The Problem

At `150%`–`200%` UI Scale on `1280×800` and `1500×700` viewports:

1. **Shared base classes lock unscaled pixel geometry:**
   - `AstrosoftView` (shared by 12 views) hardcodes `headerHeight = 50` and `panelSize = (viewSize.width, viewSize.height + 40)`.
   - `AstrosoftTable.setHeaderProperties()` locks table headers to unscaled `22px`, `setColumnWidth(wd, ...)` sets unscaled column widths, and `TitledTable` hardcodes `titleHeight = 40` and unscaled `scrollPane` dimensions.
   - `AstrosoftTabbedPane(Dimension)` sets unscaled `preferredSize`.
   - `AstrosoftDialog` (shared by 11 dialogs) sets unscaled `size`/`resetSize` via `AstroSoft.getScreenSize()` without `UIUtil.clampDialogBounds(...)`, lacks a headless/unattended guard in `setVisible(boolean)`, and initializes `dlgPanel` with `AbsoluteLayout`.
   - `ModernButton` hardcodes `86×30` in its constructor, and callers (`EphemerisView`, `PanchangView`, `ModernBirthInputDialog`, `EphemerisConfigDialog`, `MuhurtaConfigDialog`) also pass fixed unscaled `Dimension`s.
2. **Custom-layout views and dialogs clip or overflow:**
   - `PanchangView` has no outer `JScrollPane`, unscaled `LEFT_COL_WIDTH = 588` / `RIGHT_COL_WIDTH = 356` / `ROW_HEIGHT = 28` / `MULTILINE_ROW_HEIGHT = 44`, `326×316` chart, and 4 fixed `ModernButton`s.
   - `MarriageMatchView` locks `leftColPanel` (`500px`), `rightColPanel` (`660×810`), `checkPanel` (`24px` max height), `chartSize` (`296×220`), `sbSize` (`305×218`), `resizeTimelineCard` coordinates, and `GridLayout(1, 2)` inside `500px`.
   - `EphemerisView` hardcodes `316×316` chart, `356×396` `chartCard`, `30px` `advTable` header, `54×28` step combos, and 7 fixed `ModernButton`s.
   - `VargaChartView` (16 charts) has no `JScrollPane` on `vargaList` and unscaled `130×400` / `chartSize`; full-screen `AshtavargaView` (24 charts, `View.ASHTAVARGA_VIEW`) uses unscaled `tabbedPaneSize` / `chartSize`; `MuhurthaPanel` uses unscaled `setBounds`; `MuhurthaInput` uses `AbsoluteLayout` + `AbsoluteConstraints`; `EphemerisConfigDialog` extends `JDialog` directly (`820×440`, `88×32` buttons) without clamping; and `AshtavargaGuideDialog` / `MuhurtaConfigDialog` / `MuhurtaSummaryDialog` / `MuhurtaProfileDialog` contain unscaled dimensions or fonts.
3. **No multi-scale test coverage for remaining screens:** Existing tests do not verify clipping, `JTable` row/header heights, `Chart` bounds, or `0.92 × 0.90` dialog clamping across `150%`–`200%`.

--------------------------------------------------------------------------------

## Goals

*   **Shared-base scaling:** Update the 7 shared UI base/wrapper classes (`AstrosoftView`, `AstrosoftTable`, `TitledTable`, `AstrosoftTabbedPane`, `AstrosoftDialog`, `ModernButton`, `AstrosoftViewContainer`) so inherited screens scale centrally with single-ownership dimension scaling.
*   **Test-first filter (`AllRemainingScreensUiScaleTest.java`):** Exercise all remaining active views and dialogs offline across `100%`, `150%`, and `200%` on `1280×800` and `1500×700` (`en` and `ta`).
*   **Fix failing custom-layout outliers:** Ensure zero truncated visible labels/buttons/checkboxes (outside horizontal scroll), `JTable` row/header heights `>=` rendered `FontMetrics` height, `Chart` text clamped to bounds (`Chart.setClampFontToChartBounds(true)` when `> 100%`), and Tier B/C dialogs clamped to `0.92 × 0.90` of usable screen bounds with action buttons visible outside scroll areas.
*   **Preserve `100%` legacy geometry & print/export isolation:** Keep `100%` component bounds and layout geometry unchanged for `LegacyScreensRegressionTest`, and keep print pagination and exported PDF/image dimensions unaffected by `UI Scale`.

--------------------------------------------------------------------------------

## Non-Goals

*   Modifying Rollout #1 (`MyMuhurtaView`, `BalamCalendarPanel`) or Rollout #2 (`HoroscopeDashboard`, 5 standalone Tier C floating dialogs).
*   Modifying dead/superseded `BirthInputDialog.java` (verified zero callers in `AstroSoft.java`).
*   Altering print pagination, physical print page sizes, or exported PDF/image dimensions in `PrintDialog` / `ExportDialog`.
*   Live hot-reloading of `Options -> UI Scale` without restart (`STARTUP_UI_SCALE` in `UIUtil` remains the session contract).

--------------------------------------------------------------------------------

## Resolved Design Decisions

*   **Shared-First + Test-First Filter:** Fix the 7 shared UI base/wrapper classes (plus `OptionDialog` test helper) and run `AllRemainingScreensUiScaleTest.java` first, then patch only the Batch 3A views and Batch 3B dialogs that fail assertions.
*   **Single-Ownership Dimension Scaling:** Base/wrapper classes (`AstrosoftView` for `headerHeight`/`panelSize`, `TitledTable`, `AstrosoftTabbedPane`) scale incoming unscaled `Dimension`s **once** at the boundary; callers pass unscaled base constants, and all `static final Dimension` constants remain unscaled.
*   **`AstrosoftDialog` Opt-In Footer Pinning & Unattended Guard:** Guard `AstrosoftDialog.setVisible(true)` against `GraphicsEnvironment.isHeadless() || Boolean.getBoolean("astrosoft.test.unattended")` (keeping `setVisible(false)` active), apply `UIUtil.scaleDim` + `UIUtil.clampDialogBounds` in constructor and `resetSize(Dimension)`, and provide an opt-in `setScrollableBodyAndFooter(JComponent body, JComponent footer)` helper for Batch 3B dialogs whose bodies can exceed `0.92 × 0.90` screen bounds.
*   **`ModernButton` Global `> 100%` Floor:** Scale `ModernButton`'s `86×30` constructor size via `UIUtil.scaleDim`, enforce null-safe width and height floors in both `getPreferredSize()` and `getMinimumSize()` when `UIUtil.getUiScalePercent() > 100`, and clear fixed sizes on known callers.

--------------------------------------------------------------------------------

## Critical User Journeys (CUJs)

### CUJ 1: Navigating Legacy & Secondary Views at `150%`–`200%`

*   **Given**: The user sets `Options -> UI Scale` to `150%` or `200%`, restarts Astrosoft on `1280×800` or `1500×700`, and opens any remaining view (`VargaChartView`, `AshtavargaView`, `PanchangView`, `MarriageMatchView`, `EphemerisView`, `VimDasaView`, `ShadBalaView`, etc.).
*   **When**: The view lays out its headers, tables, tabbed panes, split panes, and chart grids inside `AstrosoftViewContainer`.
*   **Then**: Headers, buttons, and table rows/columns render without clipping; overflowing views scroll via `AS_NEEDED` `JScrollPane`s; and dense 16/24-chart grids stay legible down to the `8pt`/`7pt` floor via `Chart.setClampFontToChartBounds(true)`.

### CUJ 2: Using Modal Input, Config & Print/Export Dialogs at `150%`–`200%`

*   **Given**: The user is at `150%` or `200%` UI Scale on `1280×800` or `1500×700` and opens any modal dialog (`ModernBirthInputDialog`, `EphemerisConfigDialog`, `MuhurtaConfigDialog`, `PrintDialog`, `ExportDialog`, `OptionDialog`, etc.).
*   **When**: The dialog computes its scaled size and lays out its form and action footer.
*   **Then**: The dialog fits within `0.92 × 0.90` of usable screen bounds, its form scrolls when taller or wider than the screen cap, `OK`/`Cancel` buttons remain pinned and clickable outside the scroll area, and `PrintDialog`/`ExportDialog` output dimensions remain unaffected by `UI Scale`.

### CUJ 3: Preserving `100%` Legacy Geometry

*   **Given**: `Options -> UI Scale` is `100%` (default).
*   **When**: `LegacyScreensRegressionTest` and `ant test` run.
*   **Then**: All 13 legacy screens preserve their unchanged `100%` component bounds and layout geometry.

--------------------------------------------------------------------------------

## Technical Plan (Architecture)

The architecture centralizes scaling in 7 shared UI classes first (plus `OptionDialog` test support), establishes an offline test-first filter (`AllRemainingScreensUiScaleTest.java`), and then patches only the custom-layout outliers in Batch 3A (Views) and Batch 3B (Dialogs).

```text
+-------------------------------------------------------------------+
|             Shared Base & Wrapper Layer (Pass 0)                  |
| - AstrosoftView (header/panel scaling, unscaled viewSize)         |
| - AstrosoftTable + TitledTable (header height, col width, title)  |
| - AstrosoftTabbedPane (scaled paneSize)                           |
| - AstrosoftDialog (unattended guard + clamp + opt-in scroll/foot) |
| - ModernButton (scaleDim(86,30) + >100% min/pref W&H floors)      |
| - AstrosoftViewContainer (>100% JScrollPane host w/ setBounds)    |
+---------------------------------+---------------------------------+
                                  |
         +------------------------+------------------------+
         | (Test-First Filter: AllRemainingScreensUiScaleTest)
         v                                                 v
+----------------------------------+     +-----------------------------------+
| Batch 3A: Suspected View Outliers|     | Batch 3B: Suspected Dialog Outliers|
| - PanchangView, MarriageMatchView|     | - EphemerisConfigDialog           |
| - EphemerisView, VargaChartView  |     | - ModernBirthInputDialog          |
| - AshtavargaView, VimDasaView    |     | - MuhurtaConfig/Profile/Summary   |
| - YogaCombinations, MuhurthaPanel|     | - AshtavargaGuide, MuhurthaInput  |
+----------------------------------+     +-----------------------------------+
```

### 1. Shared Base & Wrapper Layer (Pass 0)
All `> 100%` behavioral changes gate on `UIUtil.getUiScalePercent() > 100` (and all `static final Dimension` fields remain unscaled base constants evaluated per instance) so `100%` layout geometry stays unchanged:
*   **`AstrosoftView`:** Keep `protected Dimension viewSize` unscaled so subclasses passing `viewSize` to `TitledTable` do not double-scale. Inside `AstrosoftView` constructors, compute `effectiveSize = UIUtil.scaleDim(viewSize)` only for `header.setPreferredSize(effectiveSize.width, UIUtil.scalePx(headerHeight))` and `panelSize = new Dimension(effectiveSize.width, effectiveSize.height + UIUtil.scalePx(40))`.
*   **`AstrosoftTable` & `TitledTable`:**
    *   In `AstrosoftTable`, preserve `header.setPreferredSize(new Dimension(getPreferredSize().width, rowHeight))` when `UIUtil.getUiScalePercent() <= 100`. When `> 100%`, update `setHeaderProperties()` (invoked by both `setTableProperties()` and `setColumnWidth(...)`) to clear the `22px` header lock and scale only header height (`headerFm.getHeight() + scalePx(6)`) without resetting custom caller `rowHeight` (such as `PanchangView`'s `28`/`44`), and invoke `UIUtil.scaleTableRowHeight(this, rowHeight, rowHeight)` after `setStyles()` in `setTableProperties()`. Scale `wd` via `UIUtil.scalePx(wd)` in `setColumnWidth(...)`.
    *   In `TitledTable`, scale `scrollPane.setPreferredSize` (and `setScrollPaneSize(Dimension)`) via `UIUtil.scaleDim(...)`, and compute header height as `Math.max(UIUtil.scalePx(titleHeight), labelPanel.getPreferredSize().height)` when `> 100%`.
*   **`AstrosoftTabbedPane`:** Scale incoming `paneSize` in `AstrosoftTabbedPane(Dimension)` via `UIUtil.scaleDim(...)` (callers pass unscaled base dimensions).
*   **`AstrosoftDialog`:**
    *   In `setVisible(boolean visible)`: if `visible && (GraphicsEnvironment.isHeadless() || Boolean.getBoolean("astrosoft.test.unattended"))`, return immediately (preserving `setVisible(false)`).
    *   In constructor and `resetSize(Dimension)`: scale `size` via `UIUtil.scaleDim(size)` and apply `UIUtil.clampDialogBounds(this, scaledSize, null)` (centering within `usable` when `savedLocation == null`) when `> 100%`.
    *   Provide `protected void setScrollableBodyAndFooter(JComponent body, JComponent footer)`: mounts a borderless `AS_NEEDED` `JScrollPane(body)` in `BorderLayout.CENTER` and pins `footer` in `BorderLayout.SOUTH` of `getContentPane()` for Batch 3B dialogs whose subclasses separate body and action buttons.
*   **`ModernButton`:** Scale default `86×30` constructor size via `UIUtil.scaleDim(86, 30)`. When `UIUtil.getUiScalePercent() > 100`, override both `getPreferredSize()` and `getMinimumSize()` with null-safe `getText()` measurement so width `>= fm.stringWidth(text) + scalePx(20)` and height `>= fm.getHeight() + scalePx(8)`.
*   **`AstrosoftViewContainer.addView(...)` (`AstroSoft.java`):** Add a central `home` child-sizing helper used by `addView`, `componentResized`, `foldNotes`, and `unfoldNotes`. When `UIUtil.getUiScalePercent() > 100`, if a non-modern view (`!isModernScreen(view) && !(view instanceof JScrollPane)`) has `(view.getX() + pref.width > viewW || view.getY() + pref.height > viewH)`, reset `view.setLocation(0, 0)`, wrap it in a borderless `AS_NEEDED` `JScrollPane` with `scrollPane.setBounds(0, 0, viewW, viewH)`, and unwrap `JScrollPane` in `home.getComponent(0)` view-identity checks.

### 2. Test-First Filter (`AllRemainingScreensUiScaleTest.java` & `OptionDialog`)
*   **`OptionDialog`:** Extract a shared private dialog-builder used by `showPaneDialog(...)` and expose package/public `createPaneDialogForTest(Component parent, Object message, String title, int optionType, int messageType, Icon icon, Object[] options, Object initialValue)` returning the `JDialog` (clamped via `UIUtil.clampDialogBounds` when `> 100%`) without calling `setVisible(true)`.
*   **`AllRemainingScreensUiScaleTest.java`:**
    *   Pre-compute `Horoscope` (`SampleHoroscopes.getMyHoroscope()`), `Ephemeris`, `Panchang`, `Compatibility`, and `Muhurtha` once in `@BeforeClass` (and populate in-memory `NumerologicalName` rows in `FindNameView`'s table model, zero HSQLDB/network calls).
    *   Use `UIUtil.withUiScaleOverrideForTest(scale)` and `UIUtil.withScreenBoundsOverrideForTest(bounds)` (`1280×800` and `1500×700`) across `en` and `ta` (`100%`, `150%`, `200%`), explicitly invoking `addNotify()`, `validate()`, and `doLayout()` on undisplayed dialogs and disposing all windows in `finally`.
    *   Assert: (a) visible `JLabel`/`AbstractButton`/`JCheckBox` `preferredSize.width <= actualWidth` when `SwingUtilities.getAncestorOfClass(JScrollPane.class, comp) == null` (or horizontal scroll disabled), (b) `JTable.getRowHeight() >= cellFm.getHeight()` and `table.getTableHeader().getHeight() >= headerFm.getHeight()`, (c) dialog bounds `<= 0.92 × 0.90` of `usable` with action buttons outside `JScrollPane`, and (d) `PrintDialog` page count/paper metrics and `ExportDialog` export dimensions identical between `100%` and `200%`.

### 3. Batch 3A: Suspected View Outliers (Patched as Flagged by Test Suite)
*   **`PanchangView`:** Pass unscaled `viewSize` to `AstrosoftView`; wrap dashboard body in a borderless `AS_NEEDED` `JScrollPane`; scale `chartSize` (`setClampFontToChartBounds(true)` when `> 100%`), `LEFT_COL_WIDTH`, `RIGHT_COL_WIDTH`, `COLUMN_GAP`, `ROW_HEIGHT`, and `MULTILINE_ROW_HEIGHT`; clear fixed `ModernButton` sizes.
*   **`MarriageMatchView`:** Pass unscaled `VIEW_SIZE` to `AstrosoftView`; scale `leftColPanel`, `rightColPanel`, `checkPanel`, `dashboardContainer`, `createCombinedProfileCard`, `banner`/`footer` max heights, `chartSize` (`setClampFontToChartBounds(true)` when `> 100%`), `chartsCard`, `sbSize`, `shadbalaCard`, and `resizeTimelineCard` coordinates via `UIUtil.scalePx`/`scaleDim` (relying on `dashboardScroll`).
*   **`EphemerisView`:** Pass unscaled `viewSize`, `basicDailyTableSize`, and `monthyTableSize` to `AstrosoftView`/`TitledTable`; scale `D1_CHART_SIZE` (`setClampFontToChartBounds(true)` when `> 100%`), `chartCard`, `advTable` header (`30px`), step combos, and clear fixed sizes on its 7 `ModernButton`s.
*   **`VargaChartView` & full-screen `AshtavargaView`:** Wrap `VargaChartView`'s 16-item `vargaList` in an `AS_NEEDED` `JScrollPane`, scale `vargaSize`/`chartSize` (`setClampFontToChartBounds(true)` when `> 100%`); in `AshtavargaView`, pass unscaled `tabbedPaneSize` to `AstrosoftTabbedPane` and scale `tabChartSize`/`gunaSize`/`panelSize` + mini-chart font clamping when `> 100%`.
*   **Other Views (`VimDasaView`, `YogaCombinationsView`, `CompatibilityView`, `MuhurthaPanel`, `FindNameView`, `BhavaView`, `PlanetView`, `ShadBalaView`, `ShadBalaBarView`):** Patch only if flagged by `AllRemainingScreensUiScaleTest` (e.g., `MuhurthaPanel.setBounds`, `VimDasaView`/`YogaCombinationsView` split/panel sizes, `CompatibilityView` chart panel sizes).

### 4. Batch 3B: Suspected Dialog Outliers (Patched as Flagged by Test Suite)
*   **Non-`AstrosoftDialog` & Muhurta Dialogs:**
    *   `EphemerisConfigDialog` (`JDialog`): scale `820×440`, `310×360`, `470×360`, clear fixed `88×32` `ModernButton` sizes, use `BorderLayout` (`CENTER` `AS_NEEDED` `JScrollPane` + `SOUTH` pinned footer), and call `UIUtil.clampDialogBounds(...)`.
    *   `AshtavargaGuideDialog` (`JDialog`): guard `showDialog(...)` against headless/unattended mode; scale `closeBtn` (`85×28`), `swatch` (`28×20`), `levelLbl` (`65×20`), `pointsLbl` (`135×20`), wrap grid in `AS_NEEDED` `JScrollPane`, and clamp via `UIUtil.clampDialogBounds(...)`.
    *   `MuhurtaConfigDialog`: scale `50×26` labels, `220×28` buttons, `400×140` `PlaceChooser`, clear `85×30` `ModernButton` sizes, use `setScrollableBodyAndFooter(...)`.
    *   `MuhurtaSummaryDialog`: scale `new Font(Font.MONOSPACED, Font.PLAIN, UIUtil.scaleFontSize(12))` (or `UIUtil.getFontAtScale`), scale `640×520` via `UIUtil.scaleDim`, clamp via `UIUtil.clampDialogBounds(...)`, pin footer outside `JScrollPane`.
    *   `MuhurtaProfileDialog`: scale `430×285` / `420×275` via `UIUtil.scaleDim` + `UIUtil.clampDialogBounds(...)`.
*   **`AstrosoftDialog` Subclasses (`ModernBirthInputDialog` + `ModernBirthDataPanel`, `CompatibilityInputDialog`, `MuhurthaInput`, `PrintDialog`, `ExportDialog`, `PlaceOptionDialog`, `TimeInputDialog`, `DiagnosticsDialog`, `ComputeNumberDialog`, `AboutDialog`):** Use `setScrollableBodyAndFooter(...)` where forms can exceed `0.92 × 0.90` screen bounds (`ModernBirthInputDialog`, `CompatibilityInputDialog`, `PrintDialog`, `ExportDialog`, `PlaceOptionDialog`, `DiagnosticsDialog`), scale `ModernBirthDataPanel.FIELD_HEIGHT`, scale `MuhurthaInput` `AbsoluteConstraints` (or convert to `GridBagLayout` + pinned footer), re-clamp `PrintDialog.resetSize(extDlgSize)` + revalidate `JScrollPane`, and keep `PrintDialog`/`ExportDialog` output pagination and PDF/image dimensions unscaled. *(Skip dead `BirthInputDialog.java`.)*

--------------------------------------------------------------------------------

## Alternatives Considered

### Alternative A: Edit All 30+ Views and Dialogs Individually Up Front

*   **Pros:** Explicit per-file control over every screen without modifying shared base classes.
*   **Cons:** Duplicates scaling and scroll-wrapping boilerplate across 30+ files, increases risk of `100%`-scale legacy regressions, and wastes effort on screens that already work once shared bases are scaled.
*   **Reason for Rejection:** Fixing the 7 shared UI classes first and using `AllRemainingScreensUiScaleTest.java` as a filter limits custom edits to actual outliers.

### Alternative B: Rely Only on `autoShow = false` Constructors Without Guarding `AstrosoftDialog.setVisible`

*   **Pros:** Leaves `AstrosoftDialog.setVisible(boolean)` unchanged.
*   **Cons:** Dialogs lacking `autoShow = false` constructors (`AboutDialog`, `DiagnosticsDialog`, `PlaceOptionDialog`, `CompatibilityInputDialog`, `AshtavargaGuideDialog`) or any accidental `setVisible(true)` call would hang `ant test`.
*   **Reason for Rejection:** Guarding `AstrosoftDialog.setVisible(true)` (and `AshtavargaGuideDialog.showDialog`) against `GraphicsEnvironment.isHeadless() || Boolean.getBoolean("astrosoft.test.unattended")` prevents test hangs.

### Alternative C: Leave `ModernButton` Unchanged and Only Patch Individual Callers

*   **Pros:** Zero modification to `ModernButton.java`.
*   **Cons:** Any caller setting a fixed `Dimension` (or inheriting `ModernButton`'s `86×30` constructor size) remains a clipping hazard at `150%`–`200%` or in Tamil.
*   **Reason for Rejection:** Enforcing width and height floors in `ModernButton.getPreferredSize()` and `getMinimumSize()` when `> 100%` prevents button clipping globally without altering `100%` layouts.

--------------------------------------------------------------------------------

## Non-Functional Requirements

*   **13-Legacy-Screen Parity:** All `> 100%` layout/wrapping/chart-clamping changes in `AstrosoftView`, `AstrosoftTable`, `AstrosoftDialog`, `ModernButton`, `AstrosoftViewContainer`, and legacy views are gated on `UIUtil.getUiScalePercent() > 100` (or no-op `scalePx` at `100%`), keeping `100%` component bounds and layout geometry unchanged for `LegacyScreensRegressionTest`.
*   **Print & Export Isolation:** `Options -> UI Scale` affects Swing interactive controls only; `PrintDialog` pagination, physical print output, and `ExportDialog` PDF/image dimensions remain invariant across `100%`–`200%`.
*   **Headless & Offline Test Isolation:** `AllRemainingScreensUiScaleTest.java` never connects to the network or HSQLDB, uses `UIUtil.withUiScaleOverrideForTest` and `UIUtil.withScreenBoundsOverrideForTest`, and disposes all created frames/dialogs in `finally` blocks.

--------------------------------------------------------------------------------

## Detailed Implementation Plan

### Target Files to Create/Modify

#### 1. Shared Base & Wrapper Classes (Pass 0)
*   **`src/app/astrosoft/ui/view/AstrosoftView.java` (Modify):** Keep `this.viewSize` unscaled; inside constructors, compute `effectiveSize = UIUtil.scaleDim(viewSize)` for `header.setPreferredSize(effectiveSize.width, UIUtil.scalePx(headerHeight))` and `panelSize = new Dimension(effectiveSize.width, effectiveSize.height + UIUtil.scalePx(40))`.
*   **`src/app/astrosoft/ui/table/AstrosoftTable.java` (Modify):** Keep `header.setPreferredSize(new Dimension(getPreferredSize().width, rowHeight))` when `<= 100%`; when `> 100%`, update `setHeaderProperties()` to scale header height without resetting custom caller `rowHeight`, invoke `UIUtil.scaleTableRowHeight(this, rowHeight, rowHeight)` after `setStyles()` in `setTableProperties()`, and scale `wd` via `UIUtil.scalePx(wd)` in `setColumnWidth(...)`.
*   **`src/app/astrosoft/ui/comp/TitledTable.java` (Modify):** Scale `scrollPane.setPreferredSize` (and `setScrollPaneSize(Dimension)`) via `UIUtil.scaleDim(...)`, and compute header height as `Math.max(UIUtil.scalePx(titleHeight), labelPanel.getPreferredSize().height)` when `> 100%`.
*   **`src/app/astrosoft/ui/comp/AstrosoftTabbedPane.java` (Modify):** Scale `paneSize` in `AstrosoftTabbedPane(Dimension)` via `UIUtil.scaleDim(...)`.
*   **`src/app/astrosoft/ui/dlg/AstrosoftDialog.java` (Modify):** Guard `setVisible(true)` against `GraphicsEnvironment.isHeadless() || Boolean.getBoolean("astrosoft.test.unattended")` (preserving `setVisible(false)`); scale `size` / `resetSize(Dimension)` via `UIUtil.scaleDim(...)` and apply `UIUtil.clampDialogBounds(this, scaledSize, null)` when `> 100%`; add `protected void setScrollableBodyAndFooter(JComponent body, JComponent footer)` (`BorderLayout` `CENTER` `AS_NEEDED` `JScrollPane` + `SOUTH` pinned footer).
*   **`src/app/astrosoft/ui/comp/modern/ModernButton.java` (Modify):** Scale constructor `86×30` size via `UIUtil.scaleDim(86, 30)`, and when `UIUtil.getUiScalePercent() > 100` enforce null-safe width (`>= fm.stringWidth(text) + scalePx(20)`) and height (`>= fm.getHeight() + scalePx(8)`) floors in both `getPreferredSize()` and `getMinimumSize()`.
*   **`src/app/astrosoft/ui/AstroSoft.java` (Modify):** Centralize `home` child bounds (`setBounds(0, 0, viewW, viewH)`) across `addView`, `componentResized`, `foldNotes`, and `unfoldNotes`; when `> 100%` wrap overflowing non-modern views (`!isModernScreen(view) && !(view instanceof JScrollPane)`) whose `(x + pref.width > viewW || y + pref.height > viewH)` in a borderless `AS_NEEDED` `JScrollPane` (resetting `loc` to `(0, 0)`), and unwrap `JScrollPane` in `home.getComponent(0)` checks.
*   **`src/app/astrosoft/ui/dlg/OptionDialog.java` (Modify):** Share a private dialog-builder between `showPaneDialog(...)` and `public static JDialog createPaneDialogForTest(...)` (clamped via `UIUtil.clampDialogBounds` when `> 100%`).

#### 2. `src/app/astrosoft/ui/test/AllRemainingScreensUiScaleTest.java` (Create — Test-First Filter)
*   **Type / Scope:** Headless multi-scale clipping, bounds, and print/export invariance suite.
*   **Proposed Changes:**
    *   Pre-compute `Horoscope` (`SampleHoroscopes.getMyHoroscope()`), `Ephemeris`, `Panchang`, `Compatibility`, and `Muhurtha` once in `@BeforeClass` (and populate in-memory `NumerologicalName` rows in `FindNameView`'s model).
    *   Test all Batch 3A views, Batch 3B dialogs, and `OptionDialog.createPaneDialogForTest(...)` across `en`/`ta` × `100%`/`150%`/`200%` with `UIUtil.withUiScaleOverrideForTest(scale)` and `UIUtil.withScreenBoundsOverrideForTest(new Rectangle(0, 0, 1280, 800))` / `(1500, 700)`.
    *   Call `addNotify()`, `validate()`, and `doLayout()` on undisplayed dialogs, dispose all windows in `finally`, and assert: zero clipped visible labels/buttons/checkboxes outside `JScrollPane`, `JTable` row/header heights `>= FontMetrics` height, dialog bounds `<= 0.92 × 0.90` of `usable` with action buttons outside `JScrollPane`, and `PrintDialog`/`ExportDialog` output dimensions/pagination invariant between `100%` and `200%`.

#### 3. Batch 3A — Custom View Outliers (Patched as Flagged by Test Suite)
*   **`PanchangView.java`**, **`MarriageMatchView.java`**, **`EphemerisView.java`**, **`VargaChartView.java`**, **`AshtavargaView.java`**, plus any additional views flagged by `AllRemainingScreensUiScaleTest` (`VimDasaView.java`, `YogaCombinationsView.java`, `CompatibilityView.java`, `MuhurthaPanel.java`, `FindNameView.java`): pass unscaled `Dimension`s to `AstrosoftView`/`TitledTable`/`AstrosoftTabbedPane`, wrap overflowing bodies (`PanchangView` dashboard, `VargaChartView` `vargaList`) in `AS_NEEDED` `JScrollPane`s, scale custom fixed dimensions/chart sizes (`Chart.setClampFontToChartBounds(true)` when `> 100%`), and clear fixed `ModernButton` sizes.

#### 4. Batch 3B — Custom Dialog Outliers (Patched as Flagged by Test Suite)
*   **`EphemerisConfigDialog.java`**, **`AshtavargaGuideDialog.java`**, **`MuhurtaConfigDialog.java`**, **`MuhurtaProfileDialog.java`**, **`MuhurtaSummaryDialog.java`**, **`ModernBirthInputDialog.java`** (+ `ModernBirthDataPanel.java`), **`CompatibilityInputDialog.java`**, **`MuhurthaInput.java`**, **`PrintDialog.java`**, **`ExportDialog.java`**, **`PlaceOptionDialog.java`**, **`DiagnosticsDialog.java`**, **`ComputeNumberDialog.java`**, **`TimeInputDialog.java`**, **`AboutDialog.java`** (as flagged by `AllRemainingScreensUiScaleTest`): use `setScrollableBodyAndFooter(...)` where forms can exceed `0.92 × 0.90`, scale custom sub-panel sizes/`AbsoluteConstraints`/`ModernBirthDataPanel` rows, re-clamp `PrintDialog.resetSize(extDlgSize)`, and keep `PrintDialog`/`ExportDialog` output dimensions unscaled. *(Skip dead `BirthInputDialog.java`.)*

#### 5. `spec/UI_ARCHITECTURE.md` & `src/app/astrosoft/ui/README.md` (Modify)
*   Document Tier B (`AstrosoftDialog` + modal `JDialog`) clamping + pinned-footer `AS_NEEDED` `JScrollPane` contract, `UIUtil.scalePx` in §5.4, `ModernButton` `> 100%` floor, `AstrosoftViewContainer` `> 100%` scroll fallback, and print/export scale isolation.

### Verification Plan

*   **Pass 0 + Test-First Filter:**
    *   `ant compile && ant test -Dtestcase=app.astrosoft.ui.test.AllRemainingScreensUiScaleTest`
*   **After Batch 3A (Views) & Batch 3B (Dialogs):**
    *   `ant test -Dtestcase=app.astrosoft.ui.test.AllRemainingScreensUiScaleTest`
    *   `ant test -Dtestcase=app.astrosoft.ui.test.ModernInputDialogsTest`
    *   `ant test`
    *   `./.agents/skills/astrosoft-regression-guardian/scripts/run_legacy_regression.sh`
    *   `./.agents/skills/astrosoft-regression-guardian/scripts/run_ui_smoke.sh`
    *   `ant deploy` (to package and verify `bin/AstroSoft.jar` before release/push)

--------------------------------------------------------------------------------

*Drafted with EGM*
