# Astrosoft Constants & Domain Enums (`app.astrosoft.consts`)

## Overview
Strongly typed astrological domain enums, lookup tables, UI command definitions, and XML tag constants.

## Interface
- **Planetary & Zodiacal Enums:** `Planet` (`[Planet.java:ofIndex]`, `[Planet.java:ofNumeroNumber]`, `[Planet.java:moolaTrikonaRasi]`, `[Planet.java:exaltedRasi]`, `[Planet.java:debilitatedRasi]`, `[Planet.java:prastharaContributors]`), `Rasi` (`[Rasi.java:ofIndex]`, `[Rasi.java:ofDeg]`, `[Rasi.java:bhava]`, `[Rasi.java:owner]`), `Nakshathra` (`[Nakshathra.java:ofDeg]`, `[Nakshathra.java:getLord]`), `Dignity`, `SignRelationship`, `FunctionalRole`, `Karaka`, `Varga`.
- **Panchanga, Muhurta & Compatibility Enums:** `Thithi` (`[Thithi.java:ofDeg]`), `Paksha` (`[Paksha.java:ofDeg]`), `Karana` (`[Karana.java:ofDeg]`), `Yoga` (`[Yoga.java:ofDeg]`), `AmirthathiYoga` (`[AmirthathiYoga.java:ofWeekdayAndNakshatra]`), `WeekDay` (`[WeekDay.java:rahuKalaStartOffset]`, `[WeekDay.java:yamaKandaStartOffset]`, `[WeekDay.java:auspiciousTimeBlocks]`), `Tara`, `ChandraHouse`, `MuhurtaEvent`, `MuhurthaRank`, `Kuta` (`[Kuta.java:totalValue]`), `Nadi` (`[Nadi.java:ofPada]`).
- **Settings, Tables & Commands:** `Ayanamsa`, `RahuNode`, `Language`, `Sex`, `Month`, `Roman`, `Alphabet` (`[Alphabet.java:isChaldeanLetter]`, `[Alphabet.java:numeroValOfOrZero]`), `NumerologyVerdict`, `Operator`, `TableStyle`, `AshtavargaName`, `AshtavargaStrength` (`[AshtavargaStrength.java:of]`), `AstroConsts` (`[AstroConsts.java:permanentRel]`, `[AstroConsts.java:getAspectTargets]`), `AstrosoftTableColumn`, `DisplayConsts`, `DisplayFormat`, `DisplayStrings`, `Command` (`[Command.java:action]`, `[Command.java:key]`), `XmlConsts`, `YogaCombination` (`[YogaCombination.java:getDefinition]`).

## Invariants
- **B.V. Raman Whole-Sign Dignity:** `Planet.moolaTrikonaRasi()`, `exaltedRasi()`, and `debilitatedRasi()` encode B.V. Raman's table for the 7 classical planets and throw `IllegalArgumentException` for nodes/Ascendant (`[Planet.java:moolaTrikonaRasi]`).
- **Modular Indexing:** `Rasi.ofIndex`, `Nakshathra.ofIndex`, `Karana.ofIndex`, `Yoga.ofIndex`, `Karaka.ofIndex`, `Varga.ofIndex`, `WeekDay.ofIndex`, and `Month.ofIndex` wrap via `Math.floorMod`.
- **Strength & Kuta Bounds:** `AshtavargaStrength.of` uses SAV (`<=25` weak, `>=30` strong) and BAV (`<=2` weak, `>=5` strong); `Kuta.totalValue()` sums to `40` (`[Kuta.java:totalValue]`).
- **UI Isolation Warning:** Calling `toString()` on localized enums (`Planet`, `Rasi`, `Nakshathra`, etc.) invokes `Internalization.getString(...)` -> `AstroSoft.getPreferences()`; use `.name()` in non-UI assertion messages.

## Side Effects
- **Localization & Preferences:** `toString()` on localized enums calls `Internalization.getString(...)` (which reads `AstroSoft.getPreferences().getLanguage()` and logs missing translations to `logs/missing_translations.log`).
- **AWT Toolkit Query:** `Command` (`KeyMaskHelper`) queries `Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()` in its static initializer (falling back to `CTRL_MASK` in headless environments) (`[Command.java:key]`).
- **Resource XML Reads:** `YogaCombination.getDefinition()` / `getResults()` reads `/resources/YogaCombinations.xml` via XPath (`[YogaCombination.java:getDefinition]`).

## Verification
- Run: `ant test -Dtestcase=app.astrosoft.consts.test.PlanetMoolaTrikonaTest` (or `ant test`)
