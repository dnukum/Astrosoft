# Specification: `MyMuhurta` Balam Calendar — Atomic Subha Hora Workbench & Event Rules

*(Validated against `Astrosoft2` via Pass 1 & Pass 2 Elephant Goldfish Model reviews and HCI design review.)*

---

## 1. Goal & Scope
Enhance `Astrosoft2`'s **MyMuhurta** Balam Calendar by replacing the binary `Filter` / `Show All` toggle button and passive HTML details panes with an **Atomic Subha Hora Workbench** and an extendable **Event Rule** selector (`JComboBox<BalamFilterMode>`):
1. **`None`** — No event-rule filtering (all transit rows and all Subha Hora slices shown as suitable; no status badge on `Date`).
2. **`Personal Balam`** — Preserves the existing `Filter` behavior (`Tara != 7` and `Chandra != 8` for all loaded profiles, using **AND** semantics when two profiles are loaded; no Nakshatra allow-list, no Vara/Thithi/Amirthathi exclusions).
3. **Event Categories (11 total — 6 Teksage + 5 Classical from Mentorship Decks / `NakshatraEventSuitability`):**
   - `Business Decisions`, `Job Interview`, `Financial Investment`, `Learning New Skill`, `Vehicle Purchase`, `Travel`
   - `Marriage`, `House Warming`, `Construction Commencement`, `Baby Shower`, `Ear Piercing`
   Applies the shared 6-rule Muhurtha suitability logic against each **atomic Subha Hora slice** inside a transit row, using **Sunrise Vara** (solar day), defensive **Rahu Kala** / **Yama Kanda** subtraction, and reason-coded badges (plus **Waxing Moon (`Shukla Paksha`)** and **Before Noon (`[sunrise, 12:00 PM)`)** checks for the baby events `Baby Shower` and `Ear Piercing`).

**Core Design Principles:**
- **Non-Destructive Visibility by Default:** Keep **all** transit rows and **all** Subha Hora slices visible by default. In the top table, badge the existing **`Date` cell** with a vector-drawn green **`✓`** (when the row is suitable / has at least one suitable slice) or red **`✗`** (when unsuitable) whenever `mode != NONE` — adding **zero new table columns** and preserving all existing column indices. In the bottom Workbench, code every slice with `✓` / `✗` and reason chips (`✗ Krishna Ashtami`, `✗ Tuesday`, `✗ Chandra 8`). Provide an optional **`Hide 0-match rows`** checkbox (`JCheckBox`) to collapse the top table to only matching rows.
- **Single Nakshatra-Parameterized Evaluator:** Subha Hora windows are first subdivided into atomic slices (constant **Transit Nakshatra**, **Transit Rasi**, **Solar Vara**, **Amirthathi Yoga**, and **Paksha/Thithi**), and then evaluated by one shared evaluator parameterized by `BalamFilterMode` (`allowedStars` and `babyEvent`).
- **No Hora Lord Split & No Artificial Karana/Nitya Yoga Splits:** Do **not** split at 1/12th planetary Hora boundaries, Karana boundaries, Nitya Yoga boundaries, or civil midnight (`00:00`).

> **Out of Scope:**
> - Teksage's Step D (hardcoded `9:00 AM – 7:00 PM` cutoff) and C-Section Birth are **not** used.
> - Teksage's Step E (`Very Good` / `Good` / `Average` rating) is **deferred**.
> - `PrintDialog` / PDF / Markdown export changes are out of scope.

---

## 2. Domain Model & Core Rules (`app.astrosoft.core.*`)

### 2.0 3-Level Time Hierarchy
Before any Event Rule is applied, the calendar decomposes time into three nested levels:

```text
Level 1: Monthly Moon-Transit Row (BalamCalendarEngine)
  └─ Constant: Transit Nakshatra, Transit Rasi (→ Tara Balam, Chandra Balam, Match stars)
       │
       ▼
Level 2: Subha Hora Windows (MuhurtaWindowsCalculator.forWindow)
  └─ Seasonally-scaled auspicious blocks (already free of Rahu Kala & Yama Kanda)
       │
       ▼
Level 3: Atomic Vedic Slices (PanchangaWindowEngine, merged across Karana/Nitya Yoga/midnight)
  └─ Constant: Solar Vara, Amirthathi Yoga, Paksha & Thithi (and [sunrise, 12:00 PM) for Baby Events)
       │
       ▼
Parameterized Event Rule (BalamFilterMode) → Pass / Fail + Reason Chips (all visible by default)
```

### 2.1 `BalamFilterMode` & Event Category Rule Model
1. **`app.astrosoft.core.BalamFilterMode`** (dropdown items, `toString()` returns display label, carrying `EnumSet<Nakshathra> getAllowedStars()`, `boolean isBabyEvent()`, and `String getChartCheckNote()`):
   - `NONE("None", null, false, "Ascendant in Subha Hora · Jupiter aspecting Ascendant or key Bhava")` — Every row and every slice passes.
   - `PERSONAL_BALAM("Personal Balam", null, false, "Ascendant in Subha Hora · Jupiter aspecting Ascendant or key Bhava")` — Row-level `Tara != 7 && Chandra != 8` for all present profiles (**AND** semantics). If a row fails, its slices carry the row-level Balam failure reason (`"Tara 7"`, `"Chandra 8"`).
   - `BUSINESS_DECISIONS("Business Decisions", ..., false, "Ascendant, its lord & Moon strong · Jupiter aspecting Ascendant or 10th/11th")` — 18 stars (`Travel` 15 $\cup$ `General` 3).
   - `JOB_INTERVIEW("Job Interview", ..., false, "Ascendant, its lord & Moon strong · Jupiter aspecting Ascendant or 10th")` — 18 stars (`Travel` 15 $\cup$ `General` 3).
   - `FINANCIAL_INVESTMENT("Financial Investment", ..., false, "Ascendant, its lord & Moon strong · 2nd, 5th, 9th, 11th unafflicted · Jupiter strong")` — 18 stars (`Travel` 15 $\cup$ `General` 3).
   - `LEARNING_NEW_SKILL("Learning New Skill", ..., false, "4th & 5th lords conjoined or Jupiter aspecting Ascendant & 4th house")` — 16 stars (`EducationCommencement` 15 $\cup$ `General` 3).
   - `VEHICLE_PURCHASE("Vehicle Purchase", ..., false, "Movable Ascendant · Houses 1, 4, 7, 8 unafflicted · Venus (Vahana Karaka) well placed")` — 15 stars (`VehicleBuying` 15 $\cup$ `General` 3).
   - `TRAVEL("Travel", ..., false, "Houses 3, 9, 12 unafflicted · Ascendant & Moon strong")` — 18 stars (`Travel` 15 $\cup$ `General` 3).
   - `MARRIAGE("Marriage", ..., false, "Houses 2, 5, 7, 8, 12 unafflicted · Venus (Kalatra Karaka) well placed · Jupiter aspecting 7th/5th")` — 14 stars (`Marriage` 13 $\cup$ `General` 3).
   - `HOUSE_WARMING("House Warming", ..., false, "Fixed Ascendant · Houses 1, 4, 9, 12 unafflicted · Venus, Moon & Mars well placed")` — 15 stars (`HouseWarming` 12 $\cup$ `General` 3).
   - `CONSTRUCTION("Construction Commencement", ..., false, "Fixed Ascendant · Houses 1, 4, 8, 12 unafflicted · Mars & Venus well placed")` — 14 stars (`ConstructionCommencement` 13 $\cup$ `General` 3).
   - `BABY_SHOWER("Baby Shower", ..., true, "Houses 8, 9 unafflicted · Jupiter aspecting Ascendant or 5th/9th")` — 13 stars (`BabyShower` 10 $\cup$ `General` 3), `babyEvent = true`.
   - `EAR_PIERCING("Ear Piercing", ..., true, "Houses 1, 3, 8 unafflicted · Jupiter aspecting Ascendant")` — 14 stars (`EarPiercing` 12 $\cup$ `General` 3), `babyEvent = true`.
2. **Reuse `NakshatraEventSuitability`:** Add a helper `public static EnumSet<Nakshathra> starsFor(MuhurtaEvent event)` on `NakshatraEventSuitability` (without altering `eventsFor(Nakshathra)`, which is covered by `NakshatraEventSuitabilityTest`) and construct `BalamFilterMode`'s star sets by unioning `NakshatraEventSuitability.starsFor(event)` with `NakshatraEventSuitability.starsFor(MuhurtaEvent.General)` (`Magam`, `Chittirai`, `Swathi`), avoiding hardcoded star-array duplication.

### 2.2 Atomic Slicing & Shared Event Category Evaluation

Keep all slicing and rule evaluation in a pure `app.astrosoft.core` class (zero `app.astrosoft.ui` imports).

#### Step 1: Atomic Subha Hora Slicing
For a `BalamRowBean` (`rowStart = row.getStartTime()`, `rowEnd = row.getEndTime()`):
1. **Place / TimeZone Guard:** When resolving `placeToUse` for `MuhurtaWindowsCalculator`, `SunriseVara` (during `SubhaHoraSlice` generation), and `BalamCalendarModel` (including inside `BalamCalendarModel`'s constructors), check `place != null && place.astrosoftTimeZone() != null && tz.hasSameRules(place.astrosoftTimeZone().getTimeZone()) ? place : null`; otherwise pass `null` so `MuhurtaWindowsCalculator` and `SunriseVara` fall back to local `06:00`/`18:00` instead of returning `emptyList()` on `set.time <= rise.time`.
   - *Important (`BalamWindowDetailsTest` compatibility):* In `MyMuhurta.getBalamWindowDetails`, keep using `amirthathiPlace()` when generating `entries` and `sunrises` so `BalamWindowDetailsTest` (line 76) continues to pass untouched on non-IST machines, while using `placeToUse` for `MuhurtaWindowsCalculator.forWindow(...)` and `SubhaHoraSlice` evaluation.
2. **DST Unification:** Extract package-private `MuhurtaWindowsCalculator.computeSolarInstant(Calendar day, Place place, boolean rise) throws Exception` and have `SunriseVara.forPlace(...)` delegate to it (preserving `SunriseSource`'s exception-throwing contract so `SunriseVara` handles its own fallback/logging and `SunriseVaraTest` passes).
3. **`Window.withBounds(...)` for `partial` Preservation:** Add `public Window withBounds(long newStart, long newEnd)` on `MuhurtaWindowsCalculator.Window` (which currently has a `private` constructor) that preserves `this.partial`. Track `partial` strictly as whether the original `Subha Hora` was clipped to `[rowStart, rowEnd)` — do **not** call `Window.clip(...)` for interior Rahu/Yama or Thithi trimming.
4. **Rahu Kala & Yama Kanda Defensive Splitting / Clipping:**
   - Add public accessors on `WeekDay` (`rahuKalaStartOffset()`, `yamaKandaStartOffset()`).
   - Extend `MuhurtaWindowsCalculator` with a **separate helper** (do **not** add them to `forDay(...)`, since `MyMuhurta.getTableData()` iterates `forDay(...)` for the Panchang table) to compute seasonally-scaled `"Rahu Kala"` and `"Yama Kanda"` `Window`s.
   - *Note:* Because `WeekDay.auspiciousTimeOffsets` already pre-carves out `rahukalaOffsets` and `yamakandaOffsets` on all 7 weekdays, real calendar days have zero Rahu/Yama overlap. Expose an injectable Core helper accepting `(List<Window> subhaHoras, List<Window> rahuYamaWindows, List<PanchangaWindowEngine.Segment> segments, BalamRowBean row, TimeZone tz, SunriseVara sunriseVara, MuhurtaProfile primary, MuhurtaProfile partner, BalamFilterMode mode)` so unit tests can deterministically test synthetic `"Rahu Kala"` / `"Yama Kanda"` overlaps (marking any overlapping sub-slice unsuitable with reason `"Rahu Kala"` or `"Yama Kanda"`).
5. **Panchanga Atomic Slicing (No Artificial Karana / Nitya Yoga / Midnight Splits):**
   - Intersect each `Subha Hora` piece with `PanchangaWindowEngine.generate(pieceStart, pieceEnd, tz, sharedSource, sharedSunriseVara)`.
   - Use `row.getTransitNakshathra()` for all segments inside the row when evaluating `AmirthathiYoga` (so any sub-second JD rounding difference between `BalamCalendarEngine` and `PanchangaWindowEngine` at `rowStart`/`rowEnd` seamlessly merges into the adjacent segment without shifting `sliceStart`).
   - When `mode != null && mode.isBabyEvent()`, also split any daytime `Subha Hora` piece that straddles local `12:00:00.000` noon at `12:00:00.000` local time.
   - **Merge adjacent `Segment`s within the same original `Subha Hora`** whenever they share the same `(Solar Vara, Paksha, Thithi, AmirthathiYoga, rahukala/yamakanda status, and babyEvent before-noon status)` — i.e., **do not** split slices across Karana, Nitya Yoga, or civil midnight (`00:00`) boundaries!
   - **Deduplicated Display Strings:** When building `getNityaYogaDisplay()`, `getKaranaDisplay()`, and `getCivilDateDisplay()` across merged segments (for the selected row in `getBalamWindowDetails`), deduplicate consecutive identical values so `A → (hh:mm a) B` is emitted only when that specific attribute actually changes within the slice.
   - **Whole-Second Ceiling & Minimum Duration:** Whenever a slice's raw `start` has non-zero milliseconds (`rawStart % 1000L != 0`, which covers both `rowStart` clipping from `SweDate.getDate(nextJd)` and interior transition splits) and `((rawStart + 999L) / 1000L) * 1000L < rawEnd`, ceiling `effStart = ((rawStart + 999L) / 1000L) * 1000L` and store `effStart` as `SubhaHoraSlice.getStart()`. This guarantees that clicking **Update** (where `MyMuhurta` sets `Calendar.MILLISECOND = 0`) never steps backward by 1–999 ms into the previous Nakshatra row or an excluded Thithi/Vara segment. Keep the slice only if `rawEnd - effStart >= 60_000L` (1 minute; or `rawEnd > effStart` if the original clipped `Subha Hora` itself was `< 60_000L`).

#### Step 2: Shared Event Category Rule Evaluation (Rules 1–6)
Evaluate each row and its atomic slices against the shared rules:
1. **Transit-Level Checks (Row-Level):**
   - **Nakshatra Allow-List (`mode.getAllowedStars()`):**
     - `row.getTransitNakshathra()` must belong to `mode.getAllowedStars()`:
       - **`BUSINESS_DECISIONS` / `JOB_INTERVIEW` / `FINANCIAL_INVESTMENT` / `TRAVEL` (18 stars):** `Ashwini`, `Rohini`, `Mrigasira`, `Punarpoosam`, `Poosam`, `Magam`, `Uththiram`, `Hastam`, `Chittirai`, `Swathi`, `Anusham`, `Moolam`, `Uththiradam`, `Thiruvonam`, `Avittam`, `Shathayam`, `Uttarattadhi`, `Revathi`
       - **`LEARNING_NEW_SKILL` (16 stars):** `Ashwini`, `Rohini`, `Thiruvaadhirai`, `Punarpoosam`, `Poosam`, `Magam`, `Uththiram`, `Hastam`, `Chittirai`, `Swathi`, `Anusham`, `Thiruvonam`, `Avittam`, `Shathayam`, `Uttarattadhi`, `Revathi`
       - **`VEHICLE_PURCHASE` (15 stars — aligned with 2021/2026 decks & `NakshatraEventSuitability.VehicleBuying`):** `Ashwini`, `Rohini`, `Mrigasira`, `Punarpoosam`, `Poosam`, `Magam`, `Uththiram`, `Hastam`, `Chittirai`, `Swathi`, `Anusham`, `Uththiradam`, `Avittam`, `Uttarattadhi`, `Revathi`
       - **`MARRIAGE` (14 stars):** `Rohini`, `Mrigasira`, `Magam`, `Uththiram`, `Hastam`, `Chittirai`, `Swathi`, `Anusham`, `Moolam`, `Uththiradam`, `Thiruvonam`, `Shathayam`, `Uttarattadhi`, `Revathi`
       - **`HOUSE_WARMING` (15 stars):** `Rohini`, `Mrigasira`, `Punarpoosam`, `Poosam`, `Magam`, `Uththiram`, `Hastam`, `Chittirai`, `Swathi`, `Anusham`, `Uththiradam`, `Thiruvonam`, `Shathayam`, `Uttarattadhi`, `Revathi`
       - **`CONSTRUCTION` (14 stars):** `Rohini`, `Mrigasira`, `Punarpoosam`, `Poosam`, `Magam`, `Uththiram`, `Chittirai`, `Swathi`, `Anusham`, `Uththiradam`, `Thiruvonam`, `Shathayam`, `Uttarattadhi`, `Revathi`
       - **`BABY_SHOWER` (13 stars):** `Rohini`, `Mrigasira`, `Punarpoosam`, `Poosam`, `Magam`, `Uththiram`, `Hastam`, `Chittirai`, `Swathi`, `Uththiradam`, `Thiruvonam`, `Uttarattadhi`, `Revathi`
       - **`EAR_PIERCING` (14 stars):** `Mrigasira`, `Thiruvaadhirai`, `Punarpoosam`, `Poosam`, `Magam`, `Uththiram`, `Hastam`, `Chittirai`, `Swathi`, `Uththiradam`, `Thiruvonam`, `Avittam`, `Uttarattadhi`, `Revathi`
     - Failure reason string: `"Star (" + row.getTransitNakshathra().toString() + ")"`.
   - **Personal Balams (OR Semantics for Event Categories, with 3rd-Paryaya Exception for Tara 3):**
     - Treat a `MuhurtaProfile` as present **only** if `profile != null && profile.getNakshathra() != null && profile.getRasi() != null`.
     - For **Event Categories**, a present profile passes if `taraNumber != 7 && !(taraNumber == 3 && paryaya != 3) && chandraHouse != 8` (i.e., `Tara = 3` / *Vipat* is rejected in the 1st and 2nd cycles, and allowed as conditional in the 3rd Paryaya `paryaya == 3`, matching `MyMuhurta.evalTaraBalam` and the 2021 mentorship rules). If **both** Person 1 and Person 2 are present, the row passes Balam if **at least one** of them passes (**OR** semantics).
     - For **`PERSONAL_BALAM`**, a present profile passes if `taraNumber != 7 && chandraHouse != 8`, and if **both** profiles are present, **both** must pass (**AND** semantics).
     - Failure reason strings (when row-level Balam fails, collected from failing profile(s) in order `[Tara, Chandra]`): `"Tara 7"`, `"Tara 3"`, `"Chandra 8"`.
2. **Slice-Level Checks (for the 11 Event Categories):**
   - **Rahu Kala / Yama Kanda** (if any synthetic/custom overlap): reason `"Rahu Kala"` or `"Yama Kanda"`.
   - **Solar Vara Check:** `slice.vara != WeekDay.Tuesday && slice.vara != WeekDay.Saturday` → reason `slice.vara.toString()` (e.g., `"Tuesday"`, `"Saturday"`).
   - **Thithi Check:** `!(slice.thithi == Thithi.Pournami || slice.isWarning())` *(covers `Amavasya`, `Pournami`, `Prathamai`, `Ashtami`, `Navami`)* → reason `slice.paksha.toString() + " " + slice.thithi.toString()` (e.g., `"Krishna Ashtami"`, `"Shukla Pournami"`).
   - **Baby Events Check (`mode.isBabyEvent()` — `BABY_SHOWER` & `EAR_PIERCING`):**
     - **Waxing Moon Required:** `slice.paksha == Paksha.Shukla` → if `Paksha.Krishna`, fail with reason `"Waning Moon (Krishna Paksha)"`.
     - **Before Noon Required (`[sunrise, 12:00 PM local)`):** Slice must fall inside the local daytime morning interval `[sunrise, 12:00:00.000)` on that civil date (where `sunrise = sharedSunriseVara.sunriseAt(slice.start)`). Any pre-sunrise nighttime (`< sunrise`) or afternoon/nighttime (`>= 12:00:00.000`) slice fails with reason `"After Noon"`.
   - **Amirthathi Yoga Check:** `AmirthathiYoga.ofWeekdayAndNakshatra(slice.vara, row.getTransitNakshathra(), false).getFirst()` must be `Amirtha` or `Siddha` → reason `yoga.toString()` (e.g., `"Marana"`, `"Prabalarishta"`).
   - **Row-Level Failure Reasons on Slices:** If the row failed Nakshatra or Personal Balam, append those row-level reasons to each slice's reasons list so the user sees all reasons in the Slice Scanner and Inspector.
   - **Canonical Reason Order:** `[Rahu Kala / Yama Kanda, Solar Vara, Thithi, Baby Event Paksha, Baby Event Time of Day, Amirthathi Yoga, Nakshatra, Personal Balam]`.
3. **Row Suitability (`BalamDateCell.isSuitable()`) & `Hide 0-match rows` Filtering:**
   - **`NONE`:** All rows have `suitable = true` (no badge drawn on `Date`).
   - **`PERSONAL_BALAM`:** A row has `suitable = true` iff it passes the row-level `Tara != 7 && Chandra != 8` check for all present profiles (**even if** a short transit row happens to have `0` overlapping Subha Horas, preserving the exact `33` / `28` row counts in `BalamCalendarFilterTest.testCase06`).
   - **11 Event Categories (`BUSINESS_DECISIONS`, etc.):** A row has `suitable = true` iff it has **at least one** passing `SubhaHoraSlice` (`slice.isSuitable() == true`).
   - When **`Hide 0-match rows`** is **unchecked (Default)**: All transit rows remain in the calendar table, with `BalamDateCell` badged via vector `✓` (green, when `suitable == true`) or `✗` (red, when `suitable == false`) whenever `mode != NONE`.
   - When **`Hide 0-match rows`** is **checked** (or in `BalamCalendarModel.filterAndTrimRows`): Keep only rows with `suitable == true`.

---

## 3. Performance, Caching & Threading (`BalamCalendarPanel` & `BalamCalendarModel`)
1. **EDT Threading & Cancellation (`BalamCalendarPanel.updateTable()`):**
   - Keep `NONE` and `PERSONAL_BALAM` **synchronous** in `updateTable()` (because under `NONE` and `PERSONAL_BALAM`, row suitability in `buildTable` is a pure O(1) row-level check requiring **zero** `MuhurtaWindowsCalculator` or `PanchangaWindowEngine` calls!).
   - For the 11 Event Categories, run `context.getBalamCalendarTable(year, month, partner, filterMode, hideZeroMatchRows)` in a `SwingWorker`.
   - Maintain a monotonic `tableRequest` counter and `tableWorker` reference alongside `detailsRequest` / `detailsWorker`.
   - Call `cancelTableRequest()` and `cancelDetailsRequest()` **unconditionally at the very top of `updateTable()`** (preventing an in-flight worker from overwriting a subsequent synchronous `NONE`/`PERSONAL_BALAM` table) and **unconditionally in `removeNotify()`** (removing the `if (w == null || !w.isDisplayable())` guard, which fails when `MyMuhurtaView.hideBalamFlyout()` calls `flyoutHost.removeAll()`).
   - Disable `updateButton` while `tableWorker` is running, and snapshot `final MyMuhurta context = muhurta;`, `currentYear`, `currentMonth`, `filterMode`, `hideZeroMatchRows`, `partnerProfile`, `primaryLabel`, and `partnerLabel` on the EDT before starting `tableWorker`.
   - Extract a shared EDT helper `applyTableData(...)` used by both sync and async paths, and remove the duplicate `requestDetails(r)` call after `table.setRowSelectionInterval(r, r)` (the `ListSelectionListener` already triggers it).
2. **Fast Ephemeris Evaluation & Short-Circuiting:**
   - Inside `BalamCalendarModel`, share a single `SwissHelper`-backed `LongitudeSource` (computing **only** `Planet.Sun` and `Planet.Moon` via `SwissHelper.getPlanetaryPosition(EnumSet.of(Planet.Sun, Planet.Moon))` without computing all 9 planets), a single `SunriseVara`, and a per-day `MuhurtaWindowsCalculator` cache across all rows.
   - When evaluating a row in `buildTable` for an Event Category: if Step 1 (Nakshatra allow-list + Personal Balam) fails, immediately mark the row `suitable = false` (0 ephemeris/solar calls). Otherwise, evaluate `Subha Hora` pieces and stop as soon as the **first** suitable `SubhaHoraSlice` is found (`suitable = true`).
   - Full slice generation + formatting (`getNityaYogaDisplay()`, `getKaranaDisplay()`, `getCivilDateDisplay()`) runs inside `MyMuhurta.getBalamWindowDetails(BalamRowBean row, MuhurtaProfile partner, EnumSet<Nakshathra> matches, BalamFilterMode mode)` on `detailsWorker` for the **single selected row**.

---

## 4. `BalamWindowDetails` & Atomic Slice Workbench UI (`app.astrosoft.beans` & `BalamCalendarPanel`)

### 4.1 `BalamWindowDetails` & `BalamDateCell` Schema Extensions (`app.astrosoft.beans`)
- **`BalamDateCell`:** Add optional `Boolean getSuitable()` (`null` in `NONE` mode, `Boolean.TRUE` / `Boolean.FALSE` in `PERSONAL_BALAM` and Event Categories) while keeping `toString()` returning `formatStart()` unchanged.
- **`BalamWindowDetails.SubhaHoraSlice` (immutable static class):**
  - `long getStart()`, `long getEnd()`, `boolean isPartial()`, `boolean isSuitable()`, `List<String> getReasons()` (unmodifiable)
  - Single-value Vedic fields: `WeekDay getVara()`, `Paksha getPaksha()`, `Thithi getThithi()`, `AmirthathiYoga getAmirthathiYoga()`
  - Deduplicated display fields: `String getNityaYogaDisplay()`, `String getKaranaDisplay()`, `String getCivilDateDisplay()`
- Add `List<SubhaHoraSlice> getSubhaHoraSlices()` on `BalamWindowDetails` (unmodifiable; existing 4-, 5-, 6-, and 7-arg `BalamWindowDetails` constructors delegate to a new 8-arg constructor with `Collections.<SubhaHoraSlice>emptyList()`).
- Add `WeekDay getVara()` to `BalamWindowDetails.Entry` (populated from `segment.vara` in `MyMuhurta.getBalamWindowDetails`, with existing 6-, 7-, and 9-arg constructors defaulting `vara` to `WeekDay.ofIndex(weekday - 1)` and delegating to a 10-arg constructor).
- Add `MyMuhurta.getBalamWindowDetails(BalamRowBean row, MuhurtaProfile partner, EnumSet<Nakshathra> matches, BalamFilterMode mode)` and `MyMuhurta.getBalamWindowDetails(Date start, Date end, EnumSet<Nakshathra> matches, BalamFilterMode mode)` (retaining 2-arg and 3-arg overloads delegating to `BalamFilterMode.NONE`).

### 4.2 `BalamCalendarPanel.java` — Atomic Subha Hora Workbench
- **Top Control Bar:**
  - Replace `JButton filterButton` with `JComboBox<BalamFilterMode> filterCombo` (`[None, Personal Balam, Business Decisions, Job Interview, Financial Investment, Learning New Skill, Vehicle Purchase, Travel, Marriage, House Warming, Construction Commencement, Baby Shower, Ear Piercing]`, defaulting to `None`, sticky across month/year navigation) and `JCheckBox hideZeroRowsCheck` (`"Hide 0-match rows"`, unchecked by default, `setEnabled(filterMode != BalamFilterMode.NONE)`, preserving its checked state across month/mode changes while treating effective `hideZeroMatchRows` as `false` when `filterMode == NONE`).
  - Expose `public JComboBox<BalamFilterMode> getFilterCombo()`, `public JCheckBox getHideZeroRowsCheck()`, and `public JList<BalamWindowDetails.SubhaHoraSlice> getSliceList()`.
- **Top Calendar Table (`Date` Column Vector Badge):**
  - Keep the exact existing 4 columns (or 6 columns when partner is loaded) — **no new table columns**.
  - Attach a custom `BalamDateCellRenderer` to `AstrosoftTableColumn.Date` that draws a crisp vector green `✓` or red `✗` icon via `Graphics2D` (mirroring `BalamStarRenderer`) when `cell.getSuitable() != null`, followed by the formatted date text.
- **Bottom Workbench:**
  1. **Time Ribbon (Top Strip):** Custom-painted horizontal `JComponent` spanning `[rowStart, rowEnd)` with `FontMetrics`-derived bar and tick height, showing passing slices in green, Thithi/Yoga/Baby-Event failures in amber, and Vara/Star/Balam failures in rose (with hover tooltips and click-to-select). Wrapping `ribbonHeader` (`UIUtil.createWrapFlowLayout`) allows title and legend to wrap cleanly on narrow viewports.
  2. **Left (~58%): `Subha Hora Timings` List (`JList<SubhaHoraSlice>`):**
     - Custom `SliceListRenderer` standardized on a 2-line layout at all UI scales (line 1: `timeLabel` + `metaLabel`, line 2: `statusPill`) with `10px` (scaled) horizontal edge padding, `FontMetrics`-derived `setFixedCellHeight(...)`, and `Graphics2D` left status bar + vector `✓` / `✗` icon.
     - **Smart Default Selection:** When `detailsWorker.done()` populates the `Subha Hora Timings` list (setting the list model atomically before enabling controls), auto-select:
       1. The timing containing `muhurta.getEventInstant()` (if `eventInstant` lies in `[slice.getStart(), slice.getEnd())`), preserving selection across **Update**;
       2. Otherwise, the **first suitable timing** (`slice.isSuitable() == true`);
       3. Otherwise, index `0` (if all timings are unsuitable).
  3. **Right (~42%): `Panchanga Details` Inspector + `Update` Button:**
     - Backed by `UIUtil.createViewportTrackingBoxPanel(BoxLayout.Y_AXIS, 8, 12, 8, 12)` (`Scrollable.getScrollableTracksViewportWidth() == true`) inside `rightScroll` (`HORIZONTAL_SCROLLBAR_NEVER`), re-measuring wrapping rows (`UIUtil.createWrappingTextArea`) on `bottomSplit` drag/resize without fixed row/card height caps.
     - Updates live when any timing is selected in `Subha Hora Timings` or the Time Ribbon.
     - Displays a wrapping `VerdictBanner` (`Suitable for <Event>` or `Not Suitable: ...` with icon pinned to the first line), wrapping grid rows (`Subha Hora Timing`, `Civil Date`, `Transit Star`, `Solar Vara`, `Paksha & Thithi`, `Amirthathi Yoga`, `Nitya Yoga`, `Karana` — guarding `\u2192` with `font.canDisplay('\u2192') ? " → " : " -> "` for Tamil font compatibility), wrapping `Abhijit Muhurta` and `Brahma Muhurta`, and the **`Muhurta Chart Check (<Event>):`** reference card (`mode.getChartCheckNote()`).
     - Keep the button text **`"Update"`** (natural content-driven sizing with scaled padding; preserving `BalamCalendarFilterTest.testCase08`) and enable `updateButton` synchronously whenever a valid table row is selected (preserving `MuhurtaSummaryTest.testBalamCalendarSelectionPersistence()`, while keeping `updateButton` disabled when `tableWorker` is in flight or no row is selected). Clicking **Update** applies the selected slice's `getStart()` (or falls back to ceilinged `rowBean.getStartTime()` if `sliceList` is empty or `detailsWorker` is still loading) via `updateAction.accept(chosenTime, rowBean.getEndTime())`.
     - `BalamCalendarPanel` scales its preferred size (`UIUtil.scaleDim(800, 390)`) and keeps proportional minimum bounds (`<= 50%` parent width, `<= 45%` parent height).
- **Iterative Hygiene in Touched Files (`AGENTS.md` & `spec/UI_ARCHITECTURE.md`):**
  - Keep `primaryProfile` in `BalamCalendarPanel` (fixing `setPeople` to guard `person1.getName() != null`).
  - Remove superseded/unused fields and dead methods in `BalamCalendarPanel` (`filterButton`, `isFiltered`, `detailsPane`, `monthLabel`, `leftDetailsPane`, `rightDetailsPane`, `horaCombo`, `HoraItem`, `buildLeftDetailsHtml`, `buildRightDetailsHtml`, `appendCandidateSets`, `appendPersonRow`, `formatNakshathras`) and `BalamCalendarModel` (`filterAndTrimRow`).
  - **Retain** `private static String buildDetailsHtml(...)` in `BalamCalendarPanel` because `BalamWindowDetailsTest` and `MuhurtaWindowsCalculatorTest` invoke it via reflection.

---

## 5. Compatibility & Verification Plan
- Retain `MyMuhurta.getBalamCalendarTable(int year, int month, MuhurtaProfile partner, boolean filter)` and `BalamCalendarModel.buildTable(int year, int month, MuhurtaProfile partnerProfile, boolean filter)` delegating to `(year, month, partner, filter ? BalamFilterMode.PERSONAL_BALAM : BalamFilterMode.NONE, filter)` (so `hideZeroMatchRows = filter`, keeping `BalamCalendarFilterTest.testCase06` passing 100%).
- Add `MyMuhurta.getBalamCalendarTable(int year, int month, MuhurtaProfile partner, BalamFilterMode mode, boolean hideZeroMatchRows)` and `BalamCalendarModel.buildTable(int year, int month, MuhurtaProfile partnerProfile, BalamFilterMode mode, boolean hideZeroMatchRows)`.
- Retain `BalamCalendarModel.filterAndTrimRows(List<BalamRowBean> rawRows, MuhurtaProfile partnerProfile)` delegating to `filterAndTrimRows(rawRows, partnerProfile, BalamFilterMode.PERSONAL_BALAM)`, and add `BalamCalendarModel.filterAndTrimRows(List<BalamRowBean> rawRows, MuhurtaProfile partnerProfile, BalamFilterMode mode)` (returning only `suitable == true` rows) for direct Core unit testing.
- **Existing Test Updates (`BalamCalendarFilterTest`):**
  - Update `testCase07_UiToggleAndStickinessAcrossMonths()` to use `panel.getFilterCombo()` and `panel.getHideZeroRowsCheck()`.
  - Update `testCase08_SubhaHoraDropdownPopulationAndUpdate()` to poll `panel.getSliceList().getModel().getSize() > 0`, select a slice, click `"Update"`, and assert that `updates.get(0)[0].getTime()` equals `chosenSlice.getStart()`.
- **New Unit Tests (`app.astrosoft.core.test.*`):**
  1. Nakshatra allow-lists across all 11 Event Categories (`BUSINESS_DECISIONS`, `JOB_INTERVIEW`, `FINANCIAL_INVESTMENT`, `LEARNING_NEW_SKILL`, `VEHICLE_PURCHASE`, `TRAVEL`, `MARRIAGE`, `HOUSE_WARMING`, `CONSTRUCTION`, `BABY_SHOWER`, `EAR_PIERCING`) and rejection of non-allowed stars.
  2. Solar Vara exclusion (`Tuesday`, `Saturday`) across civil midnight/sunrise boundaries.
  3. Thithi exclusion (`Amavasya`, `Pournami`, `Prathamai`, `Ashtami`, `Navami`) and `AmirthathiYoga` (`Amirtha`, `Siddha` only; rejecting `Marana` and `Prabalarshta`) using `row.getTransitNakshathra()`.
  4. Baby Events rules (`BABY_SHOWER`, `EAR_PIERCING`): requiring `Paksha.Shukla` (rejecting `Paksha.Krishna` with `"Waning Moon (Krishna Paksha)"`) and daytime morning `[sunrise, 12:00 PM local)` (rejecting post-midnight `00:00 AM – sunrise` and afternoon/night `>= 12:00 PM` with `"After Noon"`, and splitting daytime Subha Horas straddling `12:00 PM`).
  5. Personal Balam checks (`Tara != 7`, `Tara = 3` rejected in Paryaya 1–2 and allowed in Paryaya 3, `Chandra != 8`) including **OR** semantics for Event Categories vs. **AND** semantics for `PERSONAL_BALAM` when Person 2 is loaded.
  6. Synthetic-interval test of the atomic slicer & clipping helper against `Rahu Kala`, `Yama Kanda`, and mid-hora Thithi/Karana/Nitya Yoga transitions — verifying no artificial splits on Karana/Nitya Yoga/midnight, deduplicated transition display strings, `partial` flag preservation (`Window.withBounds`), whole-second `effStart` ceiling on both `rowStart` clips and interior splits, 1-minute minimum duration, and reason-chip ordering.
  7. Non-destructive default visibility (`hideZeroMatchRows = false` returning all rows with `BalamDateCell.getSuitable()` badges) vs. `hideZeroMatchRows = true` filtering.
- Run `astrosoft-regression-guardian` verification after implementation.