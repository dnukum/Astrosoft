# Balam Calendar Lower Panel Redesign

## Problem Statement

In `MyMuhurtaView` (`BalamCalendarPanel`), the lower workbench splits horizontally (`50/50`) between:
1. A tall vertical `Subha Hora Timings` card list (`JList<SubhaHoraSlice>`), and
2. A narrow `Panchanga Details` inspector card.

This creates three usability and layout issues:
- **Redundant vertical space:** The `TimeRibbonBar` already renders all `SubhaHoraSlice` windows visually; repeating them in a tall vertical card list steals ~50% of the width from `Panchanga Details` and compresses the calendar table above.
- **Confusing timeline header:** The header above `TimeRibbonBar` currently displays `<Nakshatra> in <Rasi> (Moon) <full start timestamp> -> <full end timestamp>`, which is easily misread as a single Subha Hora slot instead of the ~27-hour Nakshatra transit window.
- **Noisy status banner:** Every suitable slot shows a green `✓ Suitable` banner in `Panchanga Details`, adding visual clutter even when `Event Rule` is `None` or `Personal Balam`.

## Proposed Design

Reference interactive mock: [balam_calendar_redesign_mock.html](file:///Users/mukunds100/.gemini/antigravity/brain/642e8450-e2ce-4503-9e66-788a726c3c62/balam_calendar_redesign_mock.html)

### 1. Timeline Header & Axis Ticks
- **Header left label (`ribbonTitleLabel`):** When populated, display `Timeline (<TZ>)` (e.g. `Timeline (PST)`, using `details.getTimeZone().getDisplayName(details.getTimeZone().inDaylightTime(details.getStart()), TimeZone.SHORT)`). During transient loading/empty/error states (`clearWorkbench(message)`), `ribbonTitleLabel` displays the status message (e.g. `"Select a row to inspect Subha Hora Timings..."`, `"Loading Subha Hora Timings..."`). Remove `ribbonSpanLabel`.
- **Header right legend:** Keep the compact color legend (`Suitable`, `Tithi / Yoga Issue`, `Excluded (Vara / Star)`, `Rahu Kala`, `Yama Kanda`, `Abhijit`, `Brahma Muhurta`).
- **Start / End axis ticks (`TimeRibbonBar`):** Label the leftmost (`t=0`) and rightmost (`t=4`) ticks under `TimeRibbonBar` with time + short date in `details.getTimeZone()`, e.g. `04:42 PM (Dec 12)` and `07:42 PM (Dec 13)`. When the Nakshatra window straddles a calendar year boundary (checked via `Calendar.getInstance(details.getTimeZone())`), include the 4-digit year on both endpoints (e.g. `11:20 PM (Dec 31, 2026)` and `01:31 AM (Jan 1, 2027)`). Keep intermediate ticks (`t=1, 2, 3`) as `hh:mm a`, dropping `t=1`/`t=3` (and `t=2` if needed) whenever their bounding box would collide with adjacent ticks.

### 2. Compact Subha Hora Pill Strip
- Replace the 55/45 vertical `Subha Hora Timings` `JList` (`bottomSplit`, `leftPanel`, `sliceList`, `SliceListRenderer`, `sliceSummaryLabel`) with a full-width wrapping **Subha Hora pill strip** (`UIUtil.createWrapFlowLayout(FlowLayout.LEFT, ...)`) inside the scrollable `inspectorContent` (so wrapping at narrow widths or 125% DPI never starves `Panchanga Details`).
- Prefix label: `Subha Hora:` (`UIUtil.getFont(Font.BOLD, 11)`, `themeTitleFg()`).
- Each `SubhaHoraSlice` renders as a `JToggleButton` (in a `ButtonGroup` using `ActionListener` so re-clicking the active pill still fires `notifySliceSelected` and all pills cannot be deselected; `setFocusable(false)`).
- Colors reuse `ChartTheme` helpers (`themeAccent()` + `Color.WHITE` when selected; `themeHeaderBg()` + `themeSubtleBorder()` when unselected) and status icons are **vector-drawn** (`drawCheckOrCross` + vector amber warning triangle for Tithi/Yoga issues) rather than raw Unicode `✓`/`⚠`/`✕`.
- Clicking a pill or a `TimeRibbonBar` segment routes through a single `selectSlice(int idx, boolean userTriggered)` helper guarded by `syncingSliceSelection`.
- If `slices.isEmpty()`, show `"No Subha Hora Timings overlap this transit window"` in the pill strip.

### 3. Full-Width 2-Column `Panchanga Details` Card
- Render `Panchanga Details` across the full panel width inside `inspectorContent` (preserving `Scrollable` `UIUtil.createViewportTrackingBoxPanel` inside `JScrollPane`).
- **Status Banner (`VerdictBanner`):**
  - **Hide** `VerdictBanner` (and its adjacent `6px` vertical strut) when `slice == null` or `slice.isSuitable()` for **all** `Event Rule` modes (`None`, `Personal Balam`, `Marriage`, etc.).
  - **Only** show `VerdictBanner` when `slice` has a Tithi/Yoga issue (amber warning triangle + `Tithi / Yoga Issue — <reasons>`) or is excluded (red cross + `Excluded — <reasons>`).
- **2-Column Field Grid (11 fields, left-aligned values next to `FontMetrics`-measured key labels, collapsing to 1 column at `UIUtil.isTightLogicalWidth(...)`):**
  - Row 1: `Subha Hora Timing` | `Civil Date`
  - Row 2: `Transit Star` | `Solar Vara`
  - Row 3: `Paksha & Thithi` | `Nitya Yoga`
  - Row 4: `Abhijit Muhurta` | `Amirthathi Yoga`
  - Row 5: `Brahma Muhurta` | `Karana`
  - Row 6 (full-width bottom row spanning both columns): `Hora Lord`
  - Remove standalone `abhijitLabel` and `brahmaLabel` `JTextArea` fields.
  - When `slices.isEmpty()` (`slice == null`), display `Transit Star`, `Abhijit Muhurta`, and `Brahma Muhurta` in the grid.
- **Muhurta Chart Check Callout:**
  - Keep `Muhurta Chart Check (<Event>):` at the bottom of the card when `effective.isEventCategory()` is `true`, and keep it hidden for `None` and `Personal Balam`.

### 4. Test & API Compatibility
- Remove `getSliceList()`, `sliceList`, `sliceListModel`, `SliceListRenderer`, `sliceSummaryLabel`, `bottomSplit`, `abhijitLabel`, `brahmaLabel`, `ribbonSpanLabel`, and unused `PASS_*` constants.
- Expose clean pill-strip accessors (`getSliceButtons()`, `getSelectedSlice()`, `selectSlice(int)` / `getSlices()`) and update `MyMuhurtaSliderUiTest`, `MyMuhurtaUiScaleTest`, and `BalamCalendarFilterTest` accordingly.
- Verify with `ant compile`, `ant test`, and `astrosoft-regression-guardian` (`run_legacy_regression.sh`, `run_ui_smoke.sh`).

## Out of Scope
- Changing core astrological calculations (`BalamWindowDetails`, `SubhaHoraSlice`, `MuhurtaWindowsCalculator`).
- Changing the calendar table columns or `Event Rule` filter logic.
