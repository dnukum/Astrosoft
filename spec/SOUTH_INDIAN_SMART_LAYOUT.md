# Smart South Indian House Planet Layout Specification

**Document Version:** 1.2.0  
**Status:** Approved (Pure Multi-Planet Aesthetics)  
**Target:** Astrosoft 2.0 (Java 21 LTS / Swing)  
**Primary Files:**
- `src/app/astrosoft/ui/comp/chart/SmartSouthIndianHousePanel.java` (new shared component)
- `src/app/astrosoft/ui/comp/Chart.java`
- `src/app/astrosoft/ui/view/EphemerisView.java`
- `src/app/astrosoft/beans/PlanetChartData.java`
- `src/app/astrosoft/ui/comp/chart/ChartTooltips.java`

---

## 1. Purpose & Rollout Scope

Replace the rigid 3×3 `JTable` planet layout inside South Indian sign cells (`Rasi`) with a reusable, count- and width-aware placement component that:
1. Eliminates per-cell squishing (e.g., `Me(C)` shrinking to `7pt` while `Su` and `Ve` stay `12pt`).
2. Orders planets inside each sign in standard `PlanetChartData.getPlanetsInRasi()` order (`Asc, Sun, Moon, ...`).
3. Lives in a **global shared class** (`SmartSouthIndianHousePanel` in `app.astrosoft.ui.comp.chart`) usable across any screen/chart.
4. **Initial Rollout:** Opt-in via `chart.setSmartPlanetLayout(boolean)` (default `false`), enabled initially **only** on `View -> Ephemeris (Advanced, Daily)`'s D1 `Chart` so all other screens and `LegacyScreensRegressionTest` remain untouched.

---

## 2. Planet Order

Planets within each `Rasi` retain their standard `PlanetChartData.getPlanetsInRasi()` order (`Asc, Sun, Moon, ...`) and flow cleanly **Top → Bottom, Left → Right**.

---

## 3. Smart Row Distribution & Uniform Font Sizing

### 3.1 Row Distribution by Planet Count `N`
Each house box is partitioned into centered horizontal rows (no rigid 33%/33%/33% column widths):
- `N = 1`: `[1]` (centered horizontally & vertically)
- `N = 2`: `[1], [1]` (2 vertically stacked, centered rows — each planet gets 100% of the box width)
- `N = 3`: `[2], [1]` (2 planets on top row, 1 centered on bottom row)
- `N = 4`: `[2], [2]` (2 rows × 2 planets)
- `N = 5`: `[2], [2], [1]` (3 rows)
- `N = 6`: `[2], [2], [2]` (3 rows × 2 planets)
- `N = 7`: `[3], [2], [2]` (3 rows)
- `N = 8`: `[3], [3], [2]` (3 rows)
- `N >= 9`: Wrapped rows of `3` (`[3], [3], [3], ...`, e.g. `N = 10` → `[3], [3], [3], [1]`)

### 3.2 Uniform Font Size Per House & Lazy Cached Layout
- Compute layout lazily in `ensureLayout()` using actual interior bounds (`w = getWidth() > 0 ? getWidth() : houseSize.width`, `h = getHeight() > 0 ? getHeight() : houseSize.height`), invalidated when `(w, h)` changes (`fontOffset` is `final` per instance, and `Chart.rebuild()` recreates the panel). Both `paintComponent(Graphics)` and `getToolTipText(MouseEvent)` call `ensureLayout()` so tooltips and headless/offscreen tests work without requiring a prior paint.
- Start from `targetPt` (derived from `houseSize.height` + `Chart.getFontOffset()`, e.g., `14–15pt` for `~75–79px` houses, `9–10pt` for compact `<68px` houses) down to `MIN_PT = 6`:
  - Measure every planet label's width using `FontMetrics` (`UIUtil.getFont(Font.BOLD, pt)`).
  - Verify every row's width (`sum(labelWidths) + (rowCount - 1) * itemGap`) fits within `availW = w - 2 * hPad`.
  - Verify total block height (`numRows * lineHeight + (numRows - 1) * rowGap`) fits within `availH = h - 2 * vPad` (tightening `hPad`, `vPad`, and `rowGap` to `1` and `itemGap` to `4` if `pt <= 8`).
- Pick the **largest `pt`** where all rows fit, and render **every planet in that sign** at that uniform `pt`.

### 3.3 Visual Attributes & Combust/Retrograde Rendering
- **Symbols:** Uses `p.toString(DisplayFormat.SYMBOL)` (keeps `"Asc"` for `Planet.Ascendant`, consistent with South Indian charts).
- **Colors:**
  - `Planet.Ascendant`: `UIConsts.getChartAscendantColor()`
  - `Planet.Moon`: `UIConsts.getChartMoonColor()`
  - Other planets: `UIConsts.getChartPlanetForeground()`
- **Combust `(C)`:**
  - Guarded with `!p.isAsc() && pcd.getPlanetCombustion() != null && Boolean.TRUE.equals(pcd.getPlanetCombustion().get(p))`.
  - Uses deterministic compact format `sym + "(C)"`, measured *before* uniform font-size selection.
- **Retrograde `2px` Underline:**
  - Guarded with `!p.isAsc() && p != Planet.Moon && pcd.highlightRetrogrades() && pcd.getPlanetDir() != null && Boolean.TRUE.equals(pcd.getPlanetDir().get(p))`.
  - Draws a `BasicStroke(2.0f)` line `2px` below the label baseline across `labelWidth`.
- **Tamil / Dual-Script Fonts:** Uses `UIUtil.getFont(Font.BOLD, pt)`.

---

## 4. `SmartSouthIndianHousePanel` Integration & Tooltips

### 4.1 Class API (`app.astrosoft.ui.comp.chart.SmartSouthIndianHousePanel`)
- Extends `JPanel`: `setOpaque(true)`, `setBackground(UIConsts.getChartBackground())`.
- `paintComponent(Graphics)` calls `super.paintComponent(g)` (honoring `getBackground()` so `Chart.setHouseBackground(...)` works) and paints each `PlacedLabel`.
- **Hover Tooltips:**
  - `getToolTipText(MouseEvent e)`:
    - If `super.getToolTipText(e)` was explicitly set via `Chart.setHouseToolTip(...)`, respect it when not hovering a planet;
    - Hit-test `PlacedLabel.bounds` (with `2px` padding); if over a planet, return `ChartTooltips.planetToolTip(pcd, item.planet)`;
    - Otherwise return `ChartTooltips.houseToolTip(pcd, house, showHouseNumber)`.
  - Registered with `ToolTipManager.sharedInstance().registerComponent(panel)`.
- **Test Inspection Accessors:** `getPlacedLabels()` and `getResolvedFontSize()` for headless unit tests.

### 4.2 `Chart.java` & `EphemerisView.java` Wiring
- Add `private boolean smartPlanetLayout = false;` and `public void setSmartPlanetLayout(boolean enabled)` (calling `rebuild()`) on `Chart.java`, plus `Chart.getFontOffset()` accessor.
- Preserved across `Chart.rebuild()` (South ↔ North Indian, `ChartTheme`, zoom/font-offset changes).
- In `Chart.buildSouthIndian()`, when `smartPlanetLayout && isPlanetChart && dataHouses.contains(house)`:
  - Set `panel.setLayout(new BorderLayout())` and `panel.add(smartPanel, BorderLayout.CENTER)` (matching `AshtaVargaChartData` so `SmartSouthIndianHousePanel` fills the interior inside `panel`'s border without `FlowLayout` clipping).
- In `EphemerisView.updateD1Chart(int rowIndex)`:
  - Call `d1Chart.setSmartPlanetLayout(true);`.

---

## 5. Verification Plan

1. **Planet Order Test:** Verify planets in the same sign preserve `PlanetChartData.getPlanetsInRasi()` order (`Asc, Sun, Moon, ...`).
2. **Uniform Font & No-Clipping Test:** Verify Gemini (`Su`, `Me(C)`, `Ve`) in a `316×316` South Indian chart (`75×75` interior) renders all 3 labels at the **same** uniform font size (`>= 9pt`) and within `availW`.
3. **2-Planet Vertical Stack Test:** Verify 2 planets in a sign are placed on 2 distinct Y rows, both horizontally centered.
4. **Tooltip, Background & Rebuild Test:** Verify `getToolTipText(MouseEvent)` returns planet tooltip over a planet's bounds and house tooltip elsewhere, `Chart.setHouseBackground(...)` updates panel background, and `Chart.rebuild()` preserves `smartPlanetLayout`.
5. **Regression Gates:** `EphemerisAdvancedTest` + `run_legacy_regression.sh` (`OK (13 tests)`) + `LocalizationAuditTest`.
