# My Muhurta Bounded Subha Hora Slider & Sign-Change Markers

*   **Author:** dnukum
*   **Status:** Proposed
*   **Date:** 2026-12-11

--------------------------------------------------------------------------------

## Overview

In Astrosoft2's `My Muhurta` screen, an astrologer selects auspicious days through the monthly Balam Calendar and then inspects `Subha Hora Timings` (typically 1–2.5 hours long) to select a final Muhurta instant. This design replaces the `Update`-button workflow in `BalamCalendarPanel` with a **bounded minute-resolution slider** placed directly beneath the `Muhurta` chart, matching the `Muhurta` chart's width.

Clicking any Subha Hora window binds the slider to that window's `[start, end]` range and marks every D-1 Rasi sign crossing (Ascendant and the 9 planets) as red dots directly on the slider track with hover tooltips. Dragging the slider (or nudging by 1 minute with `Left` / `Right` arrow keys when focused) live-updates the `Muhurta` chart as a non-dirtying preview until explicitly saved. `Hide Balam Calendar` is replaced with a centered `Balam Calendar` checkbox in the second chart slot aligned horizontally with the slider.

## The Problem

Today, clicking a Subha Hora row in `Subha Hora Timings` and pressing `Update` only loads the start time of that window into the `Muhurta` chart. Because the Ascendant changes Rasi sign roughly every 2 hours (and faster at higher latitudes for signs of short ascension) and fast planets can also cross sign boundaries within a 1–2.5 hour Subha Hora, the start time rarely shows all available planetary layouts in that window.

To inspect later configurations inside the same Subha Hora, the astrologer must repeatedly open `Edit Date/Time`, increment minutes manually, and re-inspect the chart—with no visual indicator of when the Ascendant or any planet actually changes Rasi inside that window. At the same time, live-updating on every drag tick by reconstructing `MyMuhurta` (which builds full `Panchang` and `Horoscope` models) would stutter the Swing UI, and mutating the `.muh` document on every browse action would cause unwanted save prompts.

## Goals

*   Eliminate the `Update` button by bounding a minute-resolution `JSlider` directly under the `Muhurta` chart to the selected Subha Hora's `[start, end]` window.
*   Surface all D-1 Rasi sign crossings (Ascendant and 9 planets, including retrograde crossings) inside the active Subha Hora as red dots painted directly on the slider track, with aggregated hover tooltips showing body, old/new sign, and transition time.
*   Provide live chart updates without full model reconstruction while dragging (recomputing only D-1 `PlanetaryInfo`) and refresh `Panchanga Details`, `Muhurta Chart Check`, and the left `Summary Inspector` on slider release or `Left` / `Right` arrow-key nudge without reloading `BalamCalendarPanel`.
*   Keep slider browsing non-dirtying (`isModified()` remains `false`) while ensuring `File -> Save` / `Save As`, `Summarize`, `Print`, and `Edit Date/Time` honor the active effective instant.
*   Display `Muhurta`, the active preview time, and the bounded Subha Hora range in the `Muhurta` chart center across both South Indian and North Indian chart styles at `100%` and `125%` UI scale.
*   Replace the `Hide Balam Calendar` button with a centered `Balam Calendar` checkbox in the second chart slot aligned horizontally with the slider, and preserve the slider's bound window when `Balam Calendar` is unchecked.

## Non-Goals

*   Automatic discretization into fixed constant-Rasi interval slices or `<` / `>` slice steppers.
*   Collapsible `<<` / `>>` main left sidebar.
*   Replacing the `Muhurta` slider's native `Left` / `Right` 1-minute arrow-key stepping with custom minute-step dropdowns.

## Open Questions

None.

## Critical User Journeys (CUJs)

### CUJ 1: Initial Load, Pre-Saved `.muh`/`.asm` Sync, and Selecting a Subha Hora Window
*   **Given**: `My Muhurta` is open (new or existing `.muh`/`.asm` document).
*   **When**: (a) No Subha Hora row matches `eventInstant` yet, (b) `Balam Calendar` is opened/enabled on a pre-saved `.muh`/`.asm` when **no window is currently bound** (`boundWindowStart == null`) and `eventInstant` falls inside a `SubhaHoraSlice` on the selected date, or (c) the user clicks a different date row in the Balam Calendar table or clicks any `SubhaHoraSlice` in `Subha Hora Timings` (including an already-highlighted default slice or re-clicking the active slice) or `TimeRibbonBar`.
*   **Then**:
    *   In case (a) (and whenever `eventInstant` matches no slice on initial load, or `(end - start) < 60_000L` for a `< 1 minute` partial slice, or a newly selected date row has `0` slices or no matching row in a navigated month), the slider under `Muhurta` is disabled with no red dots and tooltip `"Select a Subha Hora timing to scrub"` (or `"Window shorter than 1 minute"` for `< 1 min` slices). If a newly selected date row has `0` slices (or `ExecutionException`), `Muhurta` chart and `Summary Inspector` remain cleanly reverted to `selectedDate`/`selectedTime`.
    *   In case (b), both `findMatchingRow()` and `findMatchingSliceIndex(...)` compare at **symmetric minute precision** (`floorToMinute(eventInstant) >= floorToMinute(start)` and `floorToMinute(eventInstant) <= floorToMinute(end)`, first-match-wins) so sub-minute hora boundary seconds (e.g., `03:34:25 PM` vs `03:34:30 PM` start, or saving at `windowEnd`) never miss, returning `-1` on miss. When `autoBindAtStart == false` (initial open / programmatic row selection), `findMatchingSliceIndex(...) >= 0`, and no window is bound yet (`boundWindowStart == null`), `BalamCalendarPanel` selects that slice in `Subha Hora Timings` / `Panchanga Details` and auto-binds `BoundedHoraSlider` positioned at `eventInstant` (suppressing `ChangeListener` during programmatic positioning) without dirtying `.muh`/`.asm`. If `Balam Calendar` is toggled back on while a window is *already* bound (CUJ 4), `showBalamFlyout()` passes `getEffectiveInstant()` and **preserves** the active bound window, `previewInstant`, and `muhurtaRasiChart` planetary positions.
    *   In case (c), switching to a different date row in `BalamCalendarPanel`'s monthly table clears any stale bound window (`clearBoundWindow()`) and immediately reverts `muhurtaRasiChart` and `Summary Inspector` to `lastMuhurta` (`selectedDate`/`selectedTime`) while `requestDetails(selectedRow, true)` loads off the EDT (guarded by `detailsRequest` and `final boolean autoBindAtStart`); once `populateWorkbench(..., true)` completes, it bypasses `matchedIdx`/`sliceAutoBindListener`, selects `selIdx = findDefaultSliceIndex(slices, null)` (first suitable slice or `0`), and automatically binds `BoundedHoraSlider` starting at `0` (`windowStart`) for that slice via `sliceSelectionListener` (non-dirtying) — or if the row has `0` slices, leaves the already-reverted `selectedDate`/`selectedTime` state intact. Similarly, clicking any `SubhaHoraSlice` (via `ListSelectionListener`, `MouseListener` on `sliceList` for already-selected rows, or `TimeRibbonBar` click) immediately binds `BoundedHoraSlider` starting at `0` (`windowStart`), triggers async transition discovery (owned by `MyMuhurtaView` so toggling `Balam Calendar` off mid-flight never cancels red dots), updates the `Muhurta` chart center (preserving `"Muhurta"` title, start time, and window range), refreshes `Panchanga Details`, `Muhurta Chart Check`, and the left `Summary Inspector` for `windowStart`, and leaves `.muh`/`.asm` clean (`isModified() == false`). Clicking a `< 1 min` partial slice still updates the `Muhurta` chart, `Panchanga Details`, and `Summary Inspector` to `windowStart` while keeping the slider disabled.

### CUJ 2: Scrubbing and Inspecting D-1 Sign Changes
*   **Given**: A Subha Hora window (e.g., `06:51 - 08:08 PM`) is bound to the slider.
*   **When**: The user hovers over a red dot on the slider track, drags the thumb, or presses `Left` / `Right` arrow keys on the focused slider, and then releases the thumb.
*   **Then**: Hovering a red dot displays a localized tooltip listing all transitions within `±5px` (scaled via `UIUtil.scalePx(...)`), e.g., `ASC: Mithuna -> Kataka at 07:18 PM`. While dragging, the `Muhurta` chart updates in-place (`Chart.updateChartData`) using D-1 `PlanetaryInfo` only (including retrograde `(R)` flags). On release or arrow nudge, `Panchanga Details`, `Muhurta Chart Check`, and the left `Summary Inspector` refresh for the previewed minute without reloading `BalamCalendarPanel`.

### CUJ 3: Non-Dirtying Preview vs. Explicit Save, Summarize, Print, and Edit Date/Time
*   **Given**: The user scrubbed the slider to `07:43 PM` without modifying any other field (`isModified() == false`).
*   **When**: The user either (a) closes/switches views without saving, (b) presses `File -> Save` / `Save As`, (c) clicks `Summarize` or `Print`, or (d) clicks `Edit Date/Time`.
*   **Then**: (a) Closing checks `doc.isModified()` only and does not show a save confirmation prompt. (b) `Save` / `Save As` commits `07:43 PM` to `MuhurtaDocument` before saving, clears preview state, and keeps the `.muh`/`.asm` file clean. (c) `Summarize` and `Print` use `getEffectiveInstant()` (`07:43 PM`). (d) `Edit Date/Time` opens pre-filled with `07:43 PM`; confirming `OK` marks `.muh`/`.asm` dirty, clears `previewInstant`, calls `clearWindow()` on the slider if `Place` changed or the new time falls outside `[windowStart, windowEnd]`, and re-positions `horaSlider.setSelectedInstant(time)` if `Place` is unchanged and `time` stays inside `[windowStart, windowEnd]`.

### CUJ 4: Toggling Balam Calendar Visibility & Option Changes
*   **Given**: `My Muhurta` has `Person 1` and/or `Person 2` loaded, with a Subha Hora bound to the slider.
*   **When**: The user unchecks and re-checks the centered `Balam Calendar` checkbox in the second chart slot, or changes preferences (`Language`, `Ayanamsa`, `RahuNode`, `ChartTheme`, `ChartStyle`).
*   **Then**: Unchecking hides the middle `Balam Calendar` panel while keeping the bound `[start, end]` slider and red dots active; re-checking restores the calendar. When neither `Person 1` nor `Person 2` is loaded, Slot 1 (`BoundedHoraSlider`) remains visible (in its unbound/disabled `"Select a Subha Hora timing to scrub"` state when no window is bound) while the Slot 2 `Balam Calendar` checkbox is disabled. Preference changes preserve `previewInstant` and the bound window, auto-localize tooltips lazily, and recompute transitions asynchronously if `Ayanamsa` or `RahuNode` changes.

## Technical Plan (Architecture)

### 1. System Data Flow

```text
SubhaHoraSlice clicked in BalamCalendarPanel
   │  1) Immediately bind [start, end] on EDT (thumb at 0 = start)
   │  2) Cancel prior worker; run SignTransitionWindowFinder with requestId
   ▼
MyMuhurtaView.bindSubhaHoraWindow(slice, transitions)
   │  - Stores bound [start, end] & transitions on MyMuhurtaView (survives hide/show)
   │  - Paints red track dots once guarded worker completes
   ▼
User drags BoundedHoraSlider or presses Left/Right (1 min)
   │
   ├─► Tier 1 (getValueIsAdjusting() == true):
   │     computeD1Preview(...) -> Chart.updateChartData(chartData, rangeSubtitle)
   │
   └─► Tier 2 (release or arrow nudge):
         Refresh Panchanga Details, Muhurta Chart Check & Summary Inspector
         (Does NOT reload monthly BalamCalendarPanel; .muh remains clean)
   │
   ├─► File -> Save / Save As: commitPendingPreview() -> doc.saveToFile(...)
   ├─► Summarize / Print: reads getEffectiveInstant()
   └─► Edit Date/Time: opens with getEffectiveInstant() (dirties .muh only on OK)
```

### 2. Core Layer (`app.astrosoft.core` & `app.astrosoft.beans`)

*   **Shared Sign-Transition Solver (`SignTransitionWindowFinder` & `SignTransition`):** Promote the per-body D-1 sign-crossing solver from `DefaultTransitChartComputation` into `app.astrosoft.core` (zero Swing imports) and promote `SignTransition` (adding `Planet body`) into `app.astrosoft.beans` (making `DefaultTransitChartComputation` delegate to the shared Core solver). For windowed queries `[windowStart, windowEnd]`, scan per body (`Planet.Ascendant` and `Planet.allPlanets()`, including Ketu mirrored from Rahu via `SwissHelper.getTransitHelper(Planet)`), advance the search cursor from the exact bisected crossing (`exactCrossing + 1000 ms`) before rounding via `AstroUtil.roundUpToMinute(Date)`, and include transitions where `transitionDate <= windowEnd`.
*   **Fast D-1 Preview Helper:** Provide a separate `computeD1Preview(Date instant, Place place, Ayanamsa ayanamsa, RahuNode rahuNode)` helper on `SwissHelper` (or Core ephemeris helper) that returns `PlanetaryInfo` with retrograde `(R)` speed flags without constructing `Panchang`, `Dasa`, `Shadbala`, or `Ashtavarga`.

### 3. UI Components (`app.astrosoft.ui`)

*   **`TimeScrubberSliderUI` & `BoundedHoraSlider` (`app.astrosoft.ui.comp`):**
    *   Extract the rounded-track and themed-thumb `BasicSliderUI` painting from `EphemerisView.dayScrubber` into a shared `TimeScrubberSliderUI` reused by both `EphemerisView` and `BoundedHoraSlider`.
    *   `BoundedHoraSlider` checks raw duration `(end.getTime() - start.getTime()) < 60_000L` first (disabling with `"Window shorter than 1 minute"` even if a `< 1 min` slice straddles a minute boundary), and otherwise normalizes `windowStart` and `windowEnd` via `floorToMinute` so integer values `[0..spanMinutes]` (`(normEnd - normStart) / 60_000L`) and `getSelectedInstant()` (`normStart + getValue() * 60_000L`) align cleanly with `AstroUtil.roundUpToMinute` transition markers (and `setSelectedInstant(Date)` clamps `floorToMinute(instant)` into `[0, spanMinutes]` without negative sub-minute offsets). Disables with `"Select a Subha Hora timing to scrub"` when unbound (shown even when disabled).
    *   Exposes `bindWindow(Date start, Date end, Place place)`, `setTransitions(List<SignTransition> transitions)`, `clearWindow()`, `Date getSelectedInstant()`, and `void setSelectedInstant(Date instant)`.
    *   Paints red marker dots (`7px` diameter scaled via `UIUtil.scalePx(...)`) visible even when the thumb rests on a dot, and formats localized tooltips lazily in `getToolTipText(MouseEvent)` (using `place.astrosoftTimeZone().getTimeZone()`, `Locale.ENGLISH`, `Rasi.toString()`, `Planet`, and `±5px` scaled hit-testing; multi-transition HTML tooltips inject `UIUtil.getHtmlFontFamily()` via `UIUtil.enableHtmlDisplayProperties`).
*   **`BalamCalendarPanel` (`app.astrosoft.ui.comp`):**
    *   Removes `updateButton` and `applySelectedTiming()`.
    *   `setContext(MyMuhurta)` clears stale `selectedWindowStart` / `selectedWindowEnd` / `currentDetails` so reloading another `.muh`/`.asm` in the same month selects the new `eventInstant` row; `addNotify()` skips redundant `requestDetails` if `currentDetails != null || detailsWorker != null`.
    *   `findMatchingRow()` and `findMatchingSliceIndex(slices, eventInstant)` compare at **symmetric minute precision** (`floorToMinute(eventInstant) >= floorToMinute(start)` and `floorToMinute(eventInstant) <= floorToMinute(end)`, first-match-wins), returning `-1` on miss. `findDefaultSliceIndex(slices, eventInstant)` delegates to `findMatchingSliceIndex` and falls back to the first suitable slice or `0` for `Panchanga Details` browsing.
    *   `requestDetails(int row, boolean autoBindAtStart)` captures `final boolean autoBindAtStart` in `detailsWorker` (no mutable panel-level `pendingRowAutoBind` field): user row clicks (`!syncingTableSelection`) pass `true`, while programmatic selections (`applyTableData`, `addNotify`) pass `false`. In `populateWorkbench(..., boolean autoBindAtStart)`: if `autoBindAtStart && !slices.isEmpty()`, bypass `matchedIdx`/`sliceAutoBindListener`, select `selIdx = findDefaultSliceIndex(slices, null)`, and call `notifySliceSelected(slices.get(selIdx))` (binding at `0`); else if `!autoBindAtStart && matchedIdx >= 0 && sliceAutoBindListener != null`, fire `sliceAutoBindListener.accept(slices.get(matchedIdx), context.getEventInstant())`. On user date-row switch (or when `applyTableData` finds `targetRow == -1`), invoke `dateRowChangedListener` so `MyMuhurtaView` clears the bound window and reverts the chart/inspector.
    *   On user slice click in `sliceList` (`ListSelectionListener` + `MouseListener` for already-selected rows, guarded by `syncingSliceSelection`) or `TimeRibbonBar`, immediately notifies `MyMuhurtaView` (`Consumer<SubhaHoraSlice>`) to bind `[start, end]` at `windowStart` (`0`).
    *   Exposes `refreshDetailsForInstant(Date previewInstant)` to update `Panchanga Details` and `Muhurta Chart Check` on Tier-2 release while preserving `sliceList` selection and without reloading the monthly Balam Calendar table.
*   **`MyMuhurtaView` & `AstroSoft` (`app.astrosoft.ui.view`, `app.astrosoft.ui`):**
    *   **Structural Per-Slot Alignment:** Co-locate each chart and its footer control inside `chartsPanel` (`BorderLayout` per slot inside `chartScrollPane`) rather than a sibling `chartControlStrip` outside `chartScrollPane`: Slot 1 pairs `Muhurta` chart with `BoundedHoraSlider` (`SOUTH`); Slot 2 pairs `Person 1 Rasi` (or a `currentChartDim.width` spacer if `person1Profile == null`) with the centered `JCheckBox("Balam Calendar")` (`SOUTH`, disabled when `!hasPeople`). Remove `chartControlStrip.setVisible(hasPeople)` so Slot 1 remains visible when no person is loaded, and do not add any external label below `Person 1 Rasi` (preserving `"Person 1\nRasi"` inside the chart center).
    *   **`Muhurta` Chart Center Formatting:** Override `getChartName()` on the `PlanetChartData` instance passed to `MyMuhurtaView`'s `Muhurta` `Chart` (and inside `applyTier1Preview`'s `Chart.updateChartData(ChartData, String)` call), using localized `"Muhurta"` (`"முகூர்த்தம்"` in Tamil) and `Locale.ENGLISH` timestamps: South Indian uses `TitleLabel` (`"<Muhurta>\n<time>"`) and `Chart.setSubtitle("(<range>)")` with `setClampFontToChartBounds(true)`; North Indian uses `"<Muhurta> · <time>"` with subtitle `"(<range>)"`. Use `Chart.updateChartData(ChartData, String)` during Tier-1 drag ticks.
    *   **Effective Instant, Lifecycle & Option Propagation:** `MyMuhurtaView` exposes `getEffectiveInstant()` (`previewInstant != null ? previewInstant : selectedDate/Time`). `refreshCharts(MyMuhurta)` uses `SignTransitionWindowFinder.computeD1Preview(previewInstant, ...)` whenever `previewInstant != null` so `showBalamFlyout()`, `hideBalamFlyout()`, divider drags, and window resizes preserve previewed planetary positions alongside the chart center title. Separate `bindSubhaHoraSlice(slice, initialInstant)` (always binds `[start, end]`, sets `thumb` to `initialInstant` or `0` with `syncingSlider = true`, and runs Tier-1 + Tier-2 updates non-dirtyingly) from async transition delivery (`applyTransitionsForWindow(start, end, transitions)`, running `transitionWorker` in `MyMuhurtaView` so hiding `Balam Calendar` mid-flight never cancels red dots). `AstroSoft.saveMuhurtaDirect()` and `saveAsMuhurtaDirect()` call `commitPendingPreview()` before `doc.saveToFile(...)` (resetting `previewInstant` to clean), while `checkSave()` continues checking `doc.isModified()` only. In `dateRowChangedListener`, call `clearBoundWindow()` followed by `refreshCharts(getOrCreateMuhurta())` and `populateSummaryInspector(getOrCreateMuhurta().getTableData())` (and likewise refresh `Summary Inspector` in `hideBalamFlyout()` if `previewInstant == null`) so `0`-slice rows, cancelled `detailsWorker`s, or errors never leave stale preview state. Changing Person 1 / Person 2 in `MyMuhurtaView` calls `clearBoundWindow()` before `updateView()`. Under `AstroSoft.optionChanged(...)`, preserve `previewInstant` and `[windowStart, windowEnd]` across `ChartTheme`/`ChartStyle`/`Language` updates and asynchronously recompute transitions when `Ayanamsa` or `RahuNode` changes.

## Alternatives Considered

### Alternative A: Automated Constant-Rasi Interval Discretization with `<` / `>` Stepper

*   **Pros**: Groups a Subha Hora window into discrete constant-Rasi slices charted at each slice's midpoint.
*   **Cons**: Requires merging or displaying sub-minute slivers when two bodies cross within seconds, adds edge cases around retrograde crossings, and forces sequential `<` / `>` stepping to discover slice durations and planetary shifts.
*   **Reason for Rejection**: Rejected by author: avoiding sub-minute sliver merging and sequential stepper edge cases makes a bounded minute slider with visual sign-change markers more direct.

### Alternative B: `View -> Ephemeris`-Style Hourly & Minute Stepper Dropdowns

*   **Pros**: Reuses the explicit `< [step ▾] >` dropdown stepper pattern from `EphemerisView` for multi-step jumping.
*   **Cons**: Adds extra vertical height under the `Muhurta` chart and is redundant for a 1–2.5 hour Subha Hora window where a `JSlider` already supports both coarse dragging and 1-minute `Left` / `Right` arrow-key nudging.
*   **Reason for Rejection**: Rejected by author: a single Subha Hora window is short enough that a bounded slider with native `Left` / `Right` 1-minute nudging avoids extra dropdown controls.

### Alternative C: Filtered `Transit Chart`-Style Sign-Change Table

*   **Pros**: Shows exact transition text (`ASC: Mithuna -> Kataka | 07:18 PM`) without hovering or dot overlap.
*   **Cons**: Consumes ~50–70px of vertical height and separates the transition list from the slider thumb being dragged.
*   **Reason for Rejection**: Rejected by author: red dots directly on the slider track with hover tooltips keep vertical height minimal while guiding slider placement.

### Alternative D: Radio Button or Custom Toggle Switch for `Balam Calendar`

*   **Pros**: A custom-painted pill toggle switch offers a modern on/off visual.
*   **Cons**: A radio button is semantically incorrect for binary panel visibility, and a custom toggle switch requires custom Swing painting across themes and UI scales.
*   **Reason for Rejection**: Rejected by author: centered `JCheckBox("Balam Calendar")` was chosen over a radio button or custom toggle switch for native Swing consistency (matching `Hide 0-match rows`).

## Non-Functional Requirements

*   **Performance & Latency**: Slider drag events (`getValueIsAdjusting() == true`) must recompute only D-1 `PlanetaryInfo` (`SwissHelper`) and call `Chart.updateChartData(...)` without invoking `MyMuhurta`, `Panchang`, or `Horoscope` construction or reloading `BalamCalendarPanel`. Windowed sign-change computation runs on `MyMuhurtaView`'s background `SwingWorker` (`transitionWorker`) so transition discovery does not block the Swing EDT and is not cancelled if `Balam Calendar` is hidden mid-flight.
*   **Localization & UI Scale**: Sign-change tooltips (`Rasi.toString()`, `Planet`) and `Muhurta` chart center labels (`"Muhurta"` / `"முகூர்த்தம்"`) must localize for English and Tamil and render without clipping at `100%` and `125%` UI scale (`compactChartSize` `272x200` and standard `348x296`), adhering to [spec/UI_ARCHITECTURE.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/UI_ARCHITECTURE.md) (no raw `<html>` in `TitleLabel`, `UIUtil.getHtmlFontFamily()` in HTML tooltips).

## Additional Resources

*   Concept brief: [concepts_brief.md](file:///Users/mukunds100/Dev/Astrosoft2/concepts_brief.md)
*   Interactive UI mock: [muhurta_slider_mock.html](file:///Users/mukunds100/.gemini/antigravity/brain/67907231-99f5-4f0d-a356-20c791d74ec3/muhurta_slider_mock.html)

## Detailed Implementation Plan

### Target Files to Create/Modify

1. **`src/app/astrosoft/beans/SignTransition.java` (Create) & `src/app/astrosoft/ui/dlg/TransitChartComputation.java` (Modify)**
   * **Type / Scope:** Shared Domain Bean & Interface.
   * **Proposed Changes:** Promote `TransitChartComputation.SignTransition` to `app.astrosoft.beans.SignTransition` adding `Planet body` (`getBody()`, `getFromRasi()`, `getToRasi()`, `getTransitionDate()`), keeping `TransitChartComputation` compatible via type alias/delegation.

2. **`src/app/astrosoft/core/SignTransitionWindowFinder.java` (Create) & `src/app/astrosoft/ui/dlg/DefaultTransitChartComputation.java` (Modify)**
   * **Type / Scope:** Core Domain Solver (zero Swing imports) + Presentation Delegation.
   * **Proposed Changes:** Extract the per-body D-1 sign-crossing solver (25-step `Ascendant` bisection and `SwissHelper.getTransitHelper(Planet)` + Ketu-from-Rahu + retrograde crossing) from `DefaultTransitChartComputation` into `SignTransitionWindowFinder` in `app.astrosoft.core`, making `DefaultTransitChartComputation.computeSignTransitions(...)` delegate to it. Expose `List<SignTransition> findTransitions(Date windowStart, Date windowEnd, Place place, Ayanamsa ayanamsa, RahuNode rahuNode)` looping per body, advancing from `exactCrossing + 1000 ms`, rounding via `AstroUtil.roundUpToMinute(Date)`, keeping transitions where `transitionDate <= windowEnd`, and sorting chronologically. Also provide `PlanetaryInfo computeD1Preview(Date instant, Place place, Ayanamsa ayanamsa, RahuNode rahuNode)` (populating retrograde `(R)` speed flags without `Panchang` or divisional/Dasa tables).

3. **`src/app/astrosoft/ui/comp/TimeScrubberSliderUI.java` (Create) & `src/app/astrosoft/ui/view/EphemerisView.java` (Modify)**
   * **Type / Scope:** Shared Swing Slider UI.
   * **Proposed Changes:** Extract `EphemerisView.dayScrubber`'s custom `BasicSliderUI` (rounded track, themed thumb, `UIUtil.scalePx(...)` sizing) into `TimeScrubberSliderUI` and update `EphemerisView` to use it.

4. **`src/app/astrosoft/ui/comp/BoundedHoraSlider.java` (Create)**
   * **Type / Scope:** Swing UI Component.
   * **Proposed Changes:** Subclass `JSlider` using `TimeScrubberSliderUI` to render a chart-width minute slider with no min/max labels and no `Set Time` button. Expose `bindWindow(Date start, Date end, Place place)`, `setTransitions(List<SignTransition> transitions)`, `clearWindow()`, `Date getSelectedInstant()`, and `void setSelectedInstant(Date instant)`. Map integer values `[0..spanMinutes]` from UTC epoch millis, disable cleanly when `spanMinutes <= 0` or unbound (displaying `"Select a Subha Hora timing to scrub"` even while disabled). Paint red marker dots (`7px` scaled via `UIUtil.scalePx(...)`) visible above the track/under the thumb, and format localized tooltips lazily inside `getToolTipText(MouseEvent)` for transitions within `±5px` (scaled), injecting `UIUtil.getHtmlFontFamily()` via `UIUtil.enableHtmlDisplayProperties` for multi-line HTML tooltips.

5. **`src/app/astrosoft/ui/comp/BalamCalendarPanel.java` (Modify)**
   * **Type / Scope:** Swing UI Panel.
   * **Proposed Changes:** Remove `updateButton`, `getUpdateButton()`, and `applySelectedTiming()`. On `sliceList` selection/click (including already-selected rows) or `TimeRibbonBar` click, notify `MyMuhurtaView` (`Consumer<SubhaHoraSlice>`) for immediate `[start, end]` binding. Pass `final boolean autoBindAtStart` to `requestDetails(int row, boolean autoBindAtStart)` (`true` on user row clicks, `false` on programmatic loads): on user date-row switch (or `targetRow == -1`), notify `dateRowChangedListener` so `MyMuhurtaView` clears the bound window and reverts the chart/inspector; in `populateWorkbench(..., autoBindAtStart)`, mutually exclusively either auto-bind `selIdx` at `0` (`autoBindAtStart == true`) or auto-bind `matchedIdx` at `eventInstant` (`!autoBindAtStart && matchedIdx >= 0`). Clear stale `selectedWindowStart`/`selectedWindowEnd`/`currentDetails` in `setContext(...)`, guard `addNotify()` with `currentDetails == null && detailsWorker == null`, use symmetric minute-precision matching (`findMatchingRow` / `findMatchingSliceIndex`), and add `refreshDetailsForInstant(Date previewInstant)` to update `Panchanga Details` and `Muhurta Chart Check` on Tier-2 release while preserving `sliceList` selection and without reloading the monthly calendar table.

6. **`src/app/astrosoft/ui/view/MyMuhurtaView.java` (Modify)**
   * **Type / Scope:** Main Feature View.
   * **Proposed Changes:**
     * Replace `balamBtn` (`Hide Balam Calendar`) with a centered `JCheckBox("Balam Calendar")`. Co-locate each chart and its footer control inside `chartsPanel` (`BorderLayout` per slot): Slot 1 holds `Muhurta` chart and `BoundedHoraSlider` (`SOUTH`); Slot 2 holds `Person 1 Rasi` (or a `currentChartDim.width` spacer when `person1Profile == null`) and centered `Balam Calendar` checkbox (`SOUTH`, disabled when `!hasPeople`). Remove `chartControlStrip.setVisible(hasPeople)` and never add an external label below `Person 1 Rasi`.
     * Store bound `[windowStart, windowEnd]` and `previewInstant` on `MyMuhurtaView`, and preserve `previewInstant` planetary positions inside `refreshCharts(MyMuhurta)` so `hideBalamFlyout()`, `showBalamFlyout()`, divider drags, and resizes never reset chart planets back to `selectedTime`. Own `transitionWorker` (guarded by monotonic `requestId` and bound-window check) in `MyMuhurtaView`. In `dateRowChangedListener`, call `clearBoundWindow()` plus `refreshCharts(getOrCreateMuhurta())` and `populateSummaryInspector(getOrCreateMuhurta().getTableData())` (and refresh `Summary Inspector` in `hideBalamFlyout()` when `previewInstant == null`). Clear bound window on Person 1 / Person 2 changes; on `Edit Date/Time OK`, unbind if `Place` changed or `time` is outside `[windowStart, windowEnd]`, else call `horaSlider.setSelectedInstant(time)`.
     * Implement 2-tier `ChangeListener` on `BoundedHoraSlider`: while `getValueIsAdjusting() == true`, call `computeD1Preview(...)` and update `muhurtaRasiChart` in-place via `Chart.updateChartData(ChartData, String)`; on release or `Left` / `Right` arrow nudge, call `BalamCalendarPanel.refreshDetailsForInstant(...)` and `populateSummaryInspector(...)` without rebuilding `BalamCalendarPanel`.
     * Override `getChartName()` on the `PlanetChartData` instance passed to `muhurtaRasiChart` (and inside `applyTier1Preview`): South Indian uses localized `"<Muhurta>\n<time>"` and `Chart.setSubtitle("(<range>)")` with `setClampFontToChartBounds(true)`; North Indian uses `"<Muhurta> · <time>"` with subtitle `"(<range>)"`.
     * Expose `getEffectiveInstant()` for `Summarize`, `Print`, and `Edit Date/Time`, plus `hasPendingPreview()` / `commitPendingPreview()`. Handle `AstroSoft.optionChanged(...)` by preserving `previewInstant` and `[windowStart, windowEnd]` and recomputing transitions asynchronously on `Ayanamsa`/`RahuNode` changes.

7. **`src/app/astrosoft/ui/AstroSoft.java` (Modify)**
   * **Type / Scope:** Application Frame / Save Lifecycle.
   * **Proposed Changes:** In `saveMuhurtaDirect()` and `saveAsMuhurtaDirect()`, call `commitPendingPreview()` on `MyMuhurtaView` immediately before `doc.saveToFile(...)` (resetting preview state to clean), while keeping `checkSave()` tied strictly to `doc.isModified()`.

8. **`src/app/astrosoft/core/test/SignTransitionWindowFinderTest.java` (Create)**
   * **Type / Scope:** Core Unit Tests.
   * **Proposed Changes:** Verify forward Ascendant crossings, multiple Ascendant crossings in a 2.5-hour high-latitude window, retrograde planet reversals, chronological sorting, `AstroUtil.roundUpToMinute` alignment, `transitionDate <= windowEnd` boundary, and zero-span (`start >= end`) handling.

9. **`src/app/astrosoft/ui/test/MyMuhurtaSliderUiTest.java` (Create)**
   * **Type / Scope:** Headless UI Contract Tests.
   * **Proposed Changes:** Verify initial disabled slider state and disabled tooltip, immediate slice binding, `MyMuhurtaView.transitionWorker` synchronization without stale-worker overwrite, pre-saved `.muh`/`.asm` minute-precision auto-bind, already-selected slice click, Option 2 date-row switch auto-bind at `0` (`autoBindAtStart == true`) vs. `0`-slice revert, `Balam Calendar` toggle preserving `previewInstant` and `muhurtaRasiChart` planetary positions, non-dirtying preview (`isModified() == false`) vs. `commitPendingPreview()`, disabled `Balam Calendar` checkbox when no person is loaded (with Slot 1 slider still visible), and `Muhurta` chart center text in South Indian and North Indian styles using `UIUtil.withUiScaleOverrideForTest(100)` and `UIUtil.withUiScaleOverrideForTest(125)`.

### Verification Plan

*   **Compilation/Build**: `ant compile`
*   **Targeted Unit & UI Tests**:
    *   `ant test -Dtestcase=app.astrosoft.core.test.SignTransitionWindowFinderTest`
    *   `ant test -Dtestcase=app.astrosoft.ui.test.MyMuhurtaSliderUiTest`
*   **Default Regression & Smoke Gates**: `ant test`, `./.agents/skills/astrosoft-regression-guardian/scripts/run_legacy_regression.sh`, and `./.agents/skills/astrosoft-regression-guardian/scripts/run_ui_smoke.sh` (verifying `100%` and `125%` UI scale, Tamil localization, and `NotesOwner` dirty-state contracts).

--------------------------------------------------------------------------------

*Drafted with EGM*
