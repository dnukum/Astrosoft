# Astrosoft Core (`app.astrosoft.core`)

## Overview
Domain calculation engines and astrological orchestrators for Astrosoft. Encapsulates planetary chart computation, divisional charts, Vimshottari Dasa, Shadbala, Ashtakavarga, Compatibility, Panchanga, and personalized Muhurta/Balam evaluation, isolated from Swing UI.

## Interface
- **Horoscope & Ephemeris:** `Horoscope` (`[Horoscope.java:createFromFile]`, `[Horoscope.java:createFromFileReadOnly]`, `[Horoscope.java:calculateAll]`, `[Horoscope.java:saveToFile]`), `Ephemeris` (`[Ephemeris.java:getPlanetChartData]`, `[Ephemeris.java:getEphemerisTable]`), `VargaCharts` (`[VargaCharts.java:genCharts]`, `[VargaCharts.java:findPosition]`).
- **Dasa & Timelines:** `Dasa`, `AbstractDasa`, `VimDasa`, `Vimshottari` (`[Vimshottari.java:getDasaTreeModel]`, `[Vimshottari.java:getVimDasaTableData]`), `DasaTimelineEngine` (`[DasaTimelineEngine.java:getTimelineRows]`), `SingleDasaTimelineEngine` (`[SingleDasaTimelineEngine.java:getTimelineTree]`).
- **Strength, Ashtakavarga & PAC:** `ShadBala` (`[ShadBala.java:getShadBala]`, `[ShadBala.java:getPlanetBalaTableData]`), `Ashtavarga` (`[Ashtavarga.java:getAshtavarga]`, `[Ashtavarga.java:getPrastharaBindu]`), `HousePACCalculator` (`[HousePACCalculator.java:calculateAll]`, `[HousePACCalculator.java:calculatePAC]`), `PlanetStatusCalculator` (`[PlanetStatusCalculator.java:dignity]`, `[PlanetStatusCalculator.java:isVargottama]`, `[PlanetStatusCalculator.java:statusMap]`).
- **Compatibility & Numerology:** `Compatibility` (`[Compatibility.java:saveToXML]`, `[Compatibility.java:createFromXML]`, `[Compatibility.java:getTotalKutaGained]`, `[Compatibility.java:evaluateNadiException]`), `NumerologyEngine` (`[NumerologyEngine.java:analyze]`), `NumerologyReadingsRepository` (`[NumerologyReadingsRepository.java:getRulerReading]`, `[NumerologyReadingsRepository.java:getCompoundReading]`).
- **Panchanga, Muhurta & Balam:** `Panchang` (`[Panchang.java:recalculate]`, `[Panchang.java:getPanchangTableData]`), `PanchangList`, `PanchangaWindowEngine` (`[PanchangaWindowEngine.java:generate]`), `PanchangTransitionHelp`, `SunriseVara` (`[SunriseVara.java:sunriseAt]`, `[SunriseVara.java:weekdayAt]`), `MuhurtaWindowsCalculator` (`[MuhurtaWindowsCalculator.java:forDay]`, `[MuhurtaWindowsCalculator.java:forWindow]`), `Muhurtha`, `MuhurtaDocument` (`[MuhurtaDocument.java:saveToFile]`, `[MuhurtaDocument.java:createFromFile]`), `MyMuhurta` (`[MyMuhurta.java:getBalamCalendarTable]`, `[MyMuhurta.java:getBalamWindowDetails]`), `BalamCalendarEngine` (`[BalamCalendarEngine.java:generateCalendar]`), `BalamCalendarModel` (`[BalamCalendarModel.java:buildTable]`, `[BalamCalendarModel.java:buildDetails]`), `BalamSliceEvaluator` (`[BalamSliceEvaluator.java:evaluateSlices]`), `NakshatraEventSuitability` (`[NakshatraEventSuitability.java:eventsFor]`, `[NakshatraEventSuitability.java:starsFor]`), `BalamFilterMode`, `BalamRank`.

## Invariants
- **No Swing UI Coupling:** Core engines must not construct Swing dialogs or depend on UI frames.
- **Canonical Baseline:** `PlanetStatusCalculator.dignity` and `isVargottama` apply B.V. Raman whole-sign rules and exclude non-classical bodies (nodes, Ascendant) (`[PlanetStatusCalculator.java:dignity]`).
- **Balam & Slice Rules:** `BalamSliceEvaluator` enforces `MIN_SLICE_MS = 60_000L` (when Hora >= 60s), always rejects Tara 7 and Chandra 8, and requires sunrise-to-noon + Shukla Paksha for baby events (`[BalamSliceEvaluator.java:evaluateSlices]`, `[BalamSliceEvaluator.java:buildReasons]`).
- **Nadi Kuta:** Madhya Nadi (both Pitta) returns `0` without checking Padas (`[Compatibility.java:evaluateNadiException]`).
- **Time-Lord Indexing:** `ShadBala.calcVaraBala` uses `Math.floorMod`/`Math.floorDiv` so pre-1900 dates remain valid (`[ShadBala.java:calcVaraBala]`).
- **Defensive Bounds:** `Ephemeris.getPlanetChartData` clamps `rowIndex` (`[Ephemeris.java:getPlanetChartData]`); `BalamCalendarEngine.generateCalendar` advances `currentJd` by at least 1 minute (`[BalamCalendarEngine.java:generateCalendar]`).

## Side Effects
- **Preferences Reads:** `Horoscope`, `Ephemeris`, `Panchang`, `MyMuhurta`, `BalamCalendarModel`, and `MuhurtaDocument` read defaults from `AstroSoft.getPreferences()`.
- **Preference Listener Registration:** `Horoscope` and `Ephemeris` implement `PreferenceChangeListener` and register on `AstroSoft.getPreferences()` (callers in batch loops must unregister via `removePreferenceChangeListener`).
- **Disk I/O:** `Horoscope`, `Compatibility`, and `MuhurtaDocument` read/write `.ash`, `.asc`, and `.muh` XML files via `XMLHelper`; `Compatibility` reads kuta `.txt` tables via `FileOps.getFromFile`.
- **Caller Mutations:** `Muhurtha` constructor mutates caller's `Calendar` (`date.add(Calendar.DATE, -2)`); `Panchang.calcPlanetaryInfo` mutates `place.setTimeZone(...)`.
- **Logging:** `Horoscope`, `ShadBala`, `SunriseVara`, and `MuhurtaWindowsCalculator` log diagnostics/warnings via `java.util.logging.Logger`.

## Verification
- Run: `ant test` (or `ant test -Dtestcase=app.astrosoft.core.test.<TestClass>`)
