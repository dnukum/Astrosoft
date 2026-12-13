# My Muhurta Bounded Subha Hora Slider & Sign-Change Markers

* **Author:** dnukum
* **Date:** 2026-12-11

## Overview

In Astrosoft2's `My Muhurta` screen, selecting a Subha Hora window currently loads only its start time when the user clicks `Update`. To inspect how the Ascendant or planets change signs later in that window, the astrologer has to manually adjust the time through `Edit Date/Time`.

This feature replaces the `Update`-button workflow with a **bounded minute-resolution slider** placed directly beneath the `Muhurta` chart (matching the `Muhurta` chart's width, with no min/max timestamps on the slider bar and no `Set Time` button). Clicking any Subha Hora in `Subha Hora Timings` bounds the slider to that window's `[start, end]` range, while red dots painted directly on the slider track mark every D-1 Rasi sign crossing (Ascendant + 9 planets) inside the window with hover tooltips.

Dragging the slider (or nudging by 1 minute with `Left` / `Right` arrow keys when focused) live-updates the `Muhurta` chart center—displaying `Muhurta`, the active preview time, and the bounded Subha Hora range—as a **non-dirtying preview** until explicitly saved. Additionally, `Hide Balam Calendar` is replaced with a centered `Balam Calendar` checkbox under `Person 1 Rasi` aligned horizontally with the slider, and the `Person 1 Natal Rasi` label below the chart is removed.

Reference interactive mock: [muhurta_slider_mock.html](file:///Users/mukunds100/.gemini/antigravity/brain/67907231-99f5-4f0d-a356-20c791d74ec3/muhurta_slider_mock.html)

## Analysis

### Codebase Integration & Reuse
* **Reusing `DefaultTransitChartComputation`:** `DefaultTransitChartComputation.computeSignTransitions(...)` already solves the next D-1 sign transition for `Ascendant` and all 9 planets. Adding a windowed loop (`computeSignTransitionsInWindow(start, end, place)`) that advances past each rounded transition minute (`AstroUtil.roundUpToMinute`) captures multiple crossings in long Subha Horas (e.g., 2–3 Ascendant shifts) and retrograde reversals without duplicating solver code.
* **Custom `BasicSliderUI` Track Painting:** Following `EphemerisView.dayScrubber`, subclassing `JSlider` with a custom `BasicSliderUI` paints the red sign-change dots directly onto the track and overrides `getToolTipText(MouseEvent)` to hit-test nearby dots (aggregating transitions within `±5px` so close crossings never hide each other). This avoids fragile `JLayeredPane` mouse-forwarding.
* **Fast Live-Drag Preview Path:** `MyMuhurtaView.createMuhurta()` constructs a full `Panchang` and `Horoscope` (Dasa, Shadbala, Ashtavarga, all Vargas), which is too heavy to run on every slider drag tick. During `slider.getValueIsAdjusting()`, live preview should recompute only D-1 `PlanetaryInfo` (`SwissHelper`) for the `Muhurta` chart and preview time readout, deferring heavier `Panchanga Details` / `Muhurta Chart Check` updates to slider release (`!getValueIsAdjusting()`).

### UX, Layout & Edge Cases
* **Non-Dirtying Preview vs. Explicit Save:** Because moving the slider does not mark the `.muh` document dirty and there is no `Set Time` button, `File -> Save` / `Save As` (or `Summarize` / `Muhurta Details`) needs an explicit contract for whether it uses the currently previewed slider instant; otherwise a user who scrubs to `07:19 PM` and presses `Cmd+S` would save the old `06:51 PM` time.
* **Chart Center & North Indian Parity:** At `compactChartSize` (`272x200` when the Balam Calendar is open) and `125%` UI scale, 3 lines (`Muhurta`, active preview time, Subha Hora range) are tight inside the South Indian 2×2 center cell (`TitleLabel` `\n` + `subtitle`) and in North Indian mode's single horizontal header strip. Font clamping (`Chart.setClampFontToChartBounds(true)`) and layout tests at `100%`/`125%` scale are required.
* **Initial Unbound & Zero-Person States:** When `My Muhurta` opens before a Subha Hora is clicked (or when `Balam Calendar` is hidden or no `Person 1`/`Person 2` profile is loaded), the slider needs a defined initial state (e.g., disabled/empty track until a Subha Hora is selected, or auto-bound to the active instant's Subha Hora). Similarly, the centered `Balam Calendar` checkbox must handle `person1Profile == null` cleanly.
* **Timezone, DST & Short Slices:** Slider offsets must be computed in minutes `[0..spanMinutes]` from `slice.getStart()` in the place's `TimeZone` (handling midnight straddles and DST), guarding against `span <= 0` on 1-minute partial slices.

## Goals vs. Non-Goals

* **In-Scope Goals:**
  * Replace `BalamCalendarPanel.updateButton` with click-to-bound on Subha Hora rows + a bounded minute slider directly under the `Muhurta` chart (matching `Muhurta` chart width, no min/max labels, no `Set Time` button).
  * Paint red D-1 sign-change dots directly on the slider track (Ascendant + 9 planets) with hover tooltips showing body, old/new sign, and transition time.
  * Support 1-minute nudging via `Left` / `Right` arrow keys when the slider has focus.
  * Show `Muhurta`, the active preview time, and the bounded Subha Hora range inside the `Muhurta` chart center.
  * Treat slider scrubbing as a non-dirtying preview until explicitly saved.
  * Replace `Hide Balam Calendar` with a centered `Balam Calendar` checkbox under `Person 1 Rasi` aligned horizontally with the slider, and remove any `Person 1 Natal Rasi` label below the chart.
* **Out-of-Scope Non-Goals:**
  * Automatic discretization into fixed interval slices or `<` / `>` slice steppers (paused in favor of the bounded slider).
  * Collapsible `<<` / `>>` main left panel.

## Alternatives Weighed

* **Automated Constant-Rasi Interval Discretization + `<` / `>` Stepper:** Paused by author because sub-minute slivers, retrograde boundary crossings, and dirty-state/stepper edge cases added unnecessary complexity compared to a bounded minute slider with visual markers.
* **Hourly + Minute Stepper (`View -> Ephemeris` style):** Simplified by author to a slider without dropdown steppers, since a single Subha Hora window is already only 1–2.5 hours long and `JSlider` supports 1-minute `Left`/`Right` arrow-key nudging.
* **Filtered `Transit Chart`-Style Sign-Change Table:** Rejected by author in favor of red dots directly on the slider track with hover tooltips to keep vertical height minimal.
* **Radio Button or Toggle Switch for Balam Calendar:** Radio button rejected for binary visibility; centered `JCheckBox("Balam Calendar")` chosen over a custom toggle switch for native Swing consistency.

## UI Layout & Control Placement

* **Main Left Sidebar (Unchanged, Non-Collapsible):** Retains the existing `Summary Inspector` (`Date/Time`, `Panchanga`, `Muhurta & Timings`, `Personal Balam`, and bottom `Summarize` + `Edit Date/Time` buttons), adding a `Previewing:` time readout alongside `Saved Time` when scrubbing.
* **Top-Right Charts & Control Row:**
  * `Personal horoscopes` selector bar (`Person 1`, `Person 2`) remains at the top.
  * Below it, Rasi charts sit side-by-side in equal-width slots: `Muhurta` (slot 1), `Person 1 Rasi` (slot 2 when loaded), `Person 2 Rasi` (slot 3 when loaded).
  * **Directly below `Muhurta` (slot 1):** The bounded minute slider (`JSlider` with custom `BasicSliderUI`), matching `Muhurta` chart width. No min/max timestamps, no hint text below, and no `Set Time` button. Red dots are painted directly on the slider track line for D-1 sign crossings with hover tooltips.
  * **Directly below slot 2 (`Person 1 Rasi` when present), on the same horizontal row as the slider:** A centered `JCheckBox("Balam Calendar")` replacing the old `Hide Balam Calendar` button (disabled when neither `Person 1` nor `Person 2` is loaded). Do not add any external label below `Person 1 Rasi`.
* **`Muhurta` Chart Center:** Displays `Muhurta`, the active preview time (`07:18 PM`), and the bounded Subha Hora range (`(06:51 - 08:08 PM)`).
* **Middle Section:** `Balam Calendar` table + timeline strip, toggled visible/hidden by the `Balam Calendar` checkbox.
* **Bottom 50/50 Split:**
  * **Bottom-Left (`Subha Hora Timings`):** Flat list of Subha Hora windows; clicking a row bounds the slider under `Muhurta`.
  * **Bottom-Right (`Panchanga Details`):** `Update` button is removed; retains the Panchanga details card and `Muhurta Chart Check` box.

## Key Decisions & Staging for Next Steps

* **Resolved Decisions:**
  * **Slider Control:** Bounded minute slider under `Muhurta` chart matching chart width, with no min/max timestamps and no `Set Time` button; `Left` / `Right` arrow keys on the focused slider nudge by 1 minute.
  * **Track Markers:** Red dots painted directly on the slider track via custom `BasicSliderUI` for D-1 Ascendant + 9-planet sign changes (reusing `DefaultTransitChartComputation` in a windowed loop on `BalamCalendarPanel`'s background worker), with aggregated hover tooltips (`±5px`).
  * **Commit-to-Save Contract:** Slider scrubbing is a non-dirtying preview (`isModified()` stays `false`). `File -> Save` / `Save As` commits the active previewed time if it differs from saved time (enabled via a pending-preview hook such as `hasPendingPreview()`, resetting to clean post-save); `Summarize` reads the previewed time; `Edit Date/Time` opens pre-filled with the previewed time and dirties `.muh` only on `OK`.
  * **2-Tier Live Update:** While dragging (`getValueIsAdjusting() == true`), recompute only D-1 `PlanetaryInfo` (`SwissHelper`) for the `Muhurta` chart and preview time readout. On slider release (`!getValueIsAdjusting()`) or arrow-key nudge, refresh `Panchanga Details`, `Muhurta Chart Check`, and the left `Summary Inspector` (`populateSummaryInspector`) without reloading `BalamCalendarPanel`.
  * **Chart Center Formatting:** South Indian uses `TitleLabel` (`"Muhurta\n07:18 PM"`) + `Chart.setSubtitle("(06:51 - 08:08 PM)")` with `setClampFontToChartBounds(true)`; North Indian branches `getChartName()` to `"Muhurta · 07:18 PM"` with subtitle `"(06:51 - 08:08 PM)"`, verified at `100%` and `125%` UI scale.
  * **Initial & Unbound States:** Slider starts disabled with no red dots and tooltip `"Select a Subha Hora timing to scrub"` until a Subha Hora is selected (and disables cleanly if `spanMinutes <= 0`). Store bound `[start, end]` and transitions on `MyMuhurtaView` so unchecking `Balam Calendar` does not discard the active slider window. Centered `JCheckBox("Balam Calendar")` sits in the second chart slot (under `Person 1 Rasi` when present, disabled when neither `Person 1` nor `Person 2` is loaded); do not add any external label below `Person 1 Rasi`; left panel remains non-collapsible.
