# Astrosoft Utilities (`app.astrosoft.util`)

## Overview
Shared infrastructure adapters and helpers: Swiss Ephemeris wrapper, date/time/angle math, localization bundle loader, file chooser/IO utilities, geocoding lookup, and build version resolution.

## Interface
- **Ephemeris & Transit:** `SwissHelper` (`[SwissHelper.java:setSweDate]`, `[SwissHelper.java:setAyanamsa]`, `[SwissHelper.java:setRahuNode]`, `[SwissHelper.java:getPlanetaryPosition]`, `[SwissHelper.java:getPlanetDirection]`, `[SwissHelper.java:getAscendantEphData]`), `TransitHelper` (`[TransitHelper.java:getTransit]`, `[TransitHelper.java:getTransitDate]`), `MuhurthaHelper`.
- **Math, Dates & Astro Helpers:** `AstroUtil` (`[AstroUtil.java:dms]`, `[AstroUtil.java:getSunRise]`, `[AstroUtil.java:getSunSet]`, `[AstroUtil.java:dateToDecimalYear]`, `[AstroUtil.java:decimalYearToDate]`, `[AstroUtil.java:roundUpToMinute]`, `[AstroUtil.java:calcPlanetInHouses]`, `[AstroUtil.java:calcPlanetLocation]`), `AstrosoftTimeZone` (`[AstrosoftTimeZone.java:getTimeZone]`), `MuhurtaDateTime` (`[MuhurtaDateTime.java:fromChooserValues]`), `Mod`, `Tuple`, `CollectionUtil`, `ComparableEntry`, `Utils`, `Timer`, `EnumUtils`.
- **Files, Localization, Places & Version:** `FileOps` (`[FileOps.java:openFileDialog]`, `[FileOps.java:getFromFile]`), `AstrosoftFileFilter` (`[AstrosoftFileFilter.java:matchesExtension]`), `Internalization` (`[Internalization.java:getString]`), `PlaceFinder` (`[PlaceFinder.java:findPlace]`), `Version` (`[Version.java:getVersion]`, `[Version.java:getDisplayVersion]`).
- **Legacy Standalone Tools:** `ExcelReader`, `PanExcelWriter`.

## Invariants
- **Ketu & Node Handling:** `SwissHelper` computes Ketu as `(rahuPos + 180.0) % 360` and defaults `getRahuNode()` to `RahuNode.getDefault()` when null (`[SwissHelper.java:calcPlanetaryPosition]`, `[SwissHelper.java:getRahuNode]`).
- **Strict Wall-Clock Validation:** `MuhurtaDateTime.fromChooserValues` uses `local.setLenient(false)` and throws `IllegalArgumentException` on invalid local times (`[MuhurtaDateTime.java:fromChooserValues]`).
- **File Picker Elevation:** UI code must open/save files via `FileOps.openFileDialog(...)` rather than raw `JFileChooser` (`[FileOps.java:openFileDialog]`).
- **Thread-Safe Version Cache:** `Version` public accessors are `synchronized` and fall back to `"Development Build"` when no manifest/properties exist (`[Version.java:getVersion]`).

## Side Effects
- **Preferences & Classpath Reads:** `SwissHelper`, `Internalization`, `AstroUtil`, and `FileOps` read `AstroSoft.getPreferences()`; `FileOps.openFileDialog` updates `astrosoftFilesDir`.
- **Disk & Network I/O:** `Internalization.getString` appends missing non-English keys to `logs/missing_translations.log`; `PlaceFinder.findPlace` performs an HTTPS GET to `https://geocoding-api.open-meteo.com/v1/search` (4s timeout) before falling back to `/resources/LatitudeLongitudes.xml`.
- **External Process / UI:** `FileOps.openFileDialog` displays Swing `JFileChooser` / `OptionDialog`; `FileOps.openDocument` executes an external PDF viewer process.

## Verification
- Run: `ant test` (and `ant test -Dtestcase=app.astrosoft.util.test.<TestClass>`)
