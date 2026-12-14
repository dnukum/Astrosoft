# Astrosoft Beans (`app.astrosoft.beans`)

## Overview
Domain data models, chart data carriers, and XML-serializable POJOs shared across `core`, `export`, and `ui`.

## Interface
- **Birth & Location:** `BirthData` (`[BirthData.java:toXMLElement]`, `[BirthData.java:valueOfXMLNode]`, `[BirthData.java:getNotes]`), `Place` (`[Place.java:getDefault]`, `[Place.java:astrosoftTimeZone]`, `[Place.java:toXMLElement]`, `[Place.java:valueOfXMLNode]`), `NotesOwner` (`[NotesOwner.java:getNotes]`, `[NotesOwner.java:setNotes]`, `[NotesOwner.java:isModified]`), `ChartEvent` (`[ChartEvent.java:ChartEvent]`).
- **Planetary & Chart Data:** `PlanetaryInfo` (`[PlanetaryInfo.java:calcCombustion]`, `[PlanetaryInfo.java:getDivChart]`, `[PlanetaryInfo.java:getPlanetLocation]`), `PlanetChartData` (`[PlanetChartData.java:getChartHouseTable]`, `[PlanetChartData.java:getCells]`), `AshtaVargaChartData` (`[AshtaVargaChartData.java:getStrength]`, `[AshtaVargaChartData.java:getChartHouseTable]`), `ChartData`, `AbstractChartData`, `HousePosition` (`[HousePosition.java:locateHouse]`, `[HousePosition.java:getBhava]`), `HousePACData` (`[HousePACData.java:toPlainText]`), `PlanetCharacter` (`[PlanetCharacter.java:getFunctionalRole]`, `[PlanetCharacter.java:FUNCTIONAL_TABLE]`), `PlanetStatus` (`[PlanetStatus.java:getDignity]`, `[PlanetStatus.java:isVargottama]`), `NakshathraPada`, `Degree`.
- **Muhurta, Balam, Numerology & Timelines:** `MuhurtaProfile`, `MuhurthaBean`, `BalamRowBean`, `BalamDateCell`, `BalamMatchCell`, `BalamWindowDetails` (`[BalamWindowDetails.java:getEntries]`, `[BalamWindowDetails.java:getSubhaHoraSlices]`), `TaraBalamResult`, `ChandraBalamResult`, `TaraChandraMatchResult`, `NumerologyReading` (`[NumerologyReading.java:getSummary]`), `NumerologyAnalysis`, `DasaTimelineRow`, `SingleDasaTimelineRow`, `Interval` (`[Interval.java:intersection]`, `[Interval.java:parseDate]`).

## Invariants
- **Immutability & Defensive Copies:** `BalamWindowDetails`, `BalamMatchCell`, `TaraChandraMatchResult`, and `HousePACData` wrap mutable collections/dates in unmodifiable views or defensive clones (`[BalamWindowDetails.java:BalamWindowDetails]`, `[BalamMatchCell.java:getMatches]`).
- **Combustion Orbs:** `PlanetaryInfo.calcCombustion` enforces B.V. Raman angular orbs (`Moon=12°`, `Mars=17°`, `Mercury=14°/12°`, `Jupiter=11°`, `Venus=10°/8°`, `Saturn=15°`) (`[PlanetaryInfo.java:calcCombustion]`).
- **Known `getPlanetRasi(Varga)` Behavior:** `PlanetaryInfo.getPlanetRasi(Varga)` mutates `this.planetRasi` in-place when `varga != Varga.Rasi` and returns an empty map; callers reading Navamsa signs must use `getDivChart(Varga.Navamsa)` (`[PlanetaryInfo.java:getPlanetRasi]`).
- **Validation Guards:** `Interval` rejects `start > end` (`[Interval.java:Interval]`); `PlanetStatus` rejects `null` dignity (`[PlanetStatus.java:PlanetStatus]`); `HousePosition.getBhava` is 1-based (`[HousePosition.java:getBhava]`).

## Side Effects
- **Caller Map Mutation:** `PlanetaryInfo` constructor inserts `Planet.Ascendant` into the caller's `planetPosition` map (`[PlanetaryInfo.java:PlanetaryInfo]`).
- **Logging & Export:** `PlanetaryInfo` logs via `java.util.logging.Logger`; `Exportable` beans (`PlanetaryInfo`, `PlanetChartData`, `AshtaVargaChartData`, `HousePosition`) delegate to `Exporter.export(...)`.

## Verification
- Run: `ant test`
