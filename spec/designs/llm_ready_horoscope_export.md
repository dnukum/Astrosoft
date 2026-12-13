# LLM-Ready XML & Markdown Horoscope Export Enhancements

*   **Author:** dnukum
*   **Status:** Approved
*   **Date:** 2026-12-07

--------------------------------------------------------------------------------

## Overview

Astrosoft2 exports horoscope calculations to XML (`HoroscopeExporter`) and converts that XML to Markdown (`AstrosoftMarkdownExporter`) for downstream analysis in Gemini Notebook and LLM workflows. This design adds four pre-computed datasets already produced by Astrosoft2's core engine to the XML and Markdown exports—chart metadata, Navamsa (D-9) sign and dignity, per-house SarvaAshtavarga (SAV) bindu (point) counts, and a 12-house Chandra Lagna Reference table—while preserving backward-compatible layouts for legacy XML files.

## The Problem

Downstream LLM consumers reading Astrosoft2 Markdown exports currently have to infer or manually compute several foundational chart facts by cross-referencing multiple tables:
1. House system and South Indian chart convention are implicit rather than stated in `Horoscope Information`, and `Chandra Lagna` (Moon sign) and its lord must be extracted from the `Planetary Positions` table.
2. Checking Rasi-vs-Navamsa (D-9) strength requires scanning the `Varga Charts` section's `Navamsa Chart` grid and manually evaluating D-9 sign dignity for each planet.
3. Checking Ashtavarga house strength requires looking up each house's sign in the `Ashtavargas` section's `SarvaAshtavarga` table rather than reading it inline in `House Analysis (PAC)` (*Placement, Aspect, Conjunction*).
4. Evaluating placements from the Moon (`Chandra Lagna`) requires computing house rotation across all 12 houses, signs, occupants, and aspects from the Moon's Rasi—an error-prone modular-arithmetic step for LLMs.

All four datasets are already computed by Astrosoft2's engine (`PlanetaryInfo`, `PlanetStatusCalculator`, `Ashtavarga`, and `HousePACCalculator`). Emitting them directly into XML and Markdown removes manual cross-table lookups and modular-arithmetic errors.

## Goals

*   **G1 (Chart Metadata):** Emit `House System` (`Whole Sign (Rasi)`), `Chart Grid Convention` (`South Indian (12-Sign Clockwise)`), `Chandra Lagna`, and `Chandra Lagna Lord` in `Horoscope-Information` and `## 1. Horoscope Information`.
*   **G2 (Navamsa D-9 Columns):** Emit `Navamsa Sign` (for planets and `Ascendant`) and `Navamsa Dignity` (for planets via `formatDignity`, `"—"` for `Ascendant` and nodes) in `Planetary-Position` and `## 2. Planetary Positions`, alongside `Vargottama` (same sign in Rasi D-1 and Navamsa D-9).
*   **G3 (House SAV):** Emit per-Rasi `SarvaAshtavarga` bindu counts (`SAV`) in `House-PAC` and as the rightmost column (after `Classifications`) in `## 4. House Analysis (PAC)`.
*   **G4 (Chandra Lagna Reference):** Emit a 12-house `Chandra-House-Analysis` section and `## 5. Chandra Lagna Reference` Markdown table counted from `moonRasi`, using the 6-column layout (`House from Moon`, `Rasi`, `Sign Lord`, `Occupants`, `Aspects Received`, `Corresponding Natal Lagna House`).
*   **G5 (Backward Compatibility & Verification):** Feature-detect new XML tags in `AstrosoftMarkdownExporter` so legacy XML files render without blank columns, verify `BatchHoroscopeExporterTest` PDF generation continues to succeed, and cover both new and legacy paths in `ant test`.

## Non-Goals

*   **NG1:** Implementing Natural Karaka (`Naisargika`) house mappings, *Karako Bhava Nashaya* flags, or *Kartari* hemming in Astrosoft2 (deferred to the Gemini Notebook evaluation layer; no unverified rules will be synthesized).
*   **NG2:** Adding `Lord Placed`, `Lord Dignity`, or `SAV` columns to the `Chandra Lagna Reference` table in v1.
*   **NG3:** Adding a `Sandhi Proximity` column to `Planetary Positions`.
*   **NG4:** Changing the Vimshottari Dasa horizon or modifying `horoscope2pdf.xsl` (out of scope for v1).

## Open Questions

*   None. All v1 scope, backward-compatibility, Navamsa `Ascendant`, and Chandra Lagna column decisions were resolved in [concepts_brief.md](../../concepts_brief.md) and the subsequent EGM design review.

## Critical User Journeys (CUJs)

### CUJ 1: Exporting a Horoscope to XML and Markdown for LLM Analysis

*   **Given**: A valid `.ash` (Astrosoft horoscope) chart file loaded into `Horoscope` and exported via `AstrosoftExporter` / `BatchHoroscopeCli` / `HoroscopeExporter` followed by `AstrosoftMarkdownExporter`.
*   **When**: The XML and Markdown exports are generated.
*   **Then**:
    *   `Horoscope Information` includes `House System`, `Chart Grid Convention`, `Chandra Lagna`, and `Chandra Lagna Lord`.
    *   `Planetary Positions` includes `Navamsa Sign` (with D-9 Lagna for `Ascendant`) and `Navamsa Dignity` (`"—"` for `Ascendant`, `Rahu`, `Ketu`).
    *   `House Analysis (PAC)` includes `SAV` as the rightmost column for each house `1–12`.
    *   `## 5. Chandra Lagna Reference` appears after `House Analysis (PAC)` with the 6-column table for Houses `1–12` from Moon.
    *   PDF generation (`FOPTransformer`) continues to succeed without XSLT/FOP errors.

### CUJ 2: Converting a Legacy Horoscope XML File to Markdown

*   **Given**: An existing XML file exported by an earlier version of Astrosoft2 (such as `tests/charts/sample_chart_1_horoscope.xml`) that lacks `<Navamsa-Sign>`, `<SAV>`, and `<Chandra-House-Analysis>`.
*   **When**: `AstrosoftMarkdownExporter.exportToMarkdown` converts the legacy XML to Markdown.
*   **Then**: The converter omits the `Navamsa Sign`, `Navamsa Dignity`, `SAV`, and `Chandra Lagna Reference` section rather than emitting empty columns or broken tables, preserving identical Markdown output for legacy XML inputs.

## Technical Plan (Architecture)

### Data Flow & Layer Boundaries

Astrosoft2's export pipeline separates core astrological computation (`app.astrosoft.core`, `beans`, `consts`) from XML serialization (`HoroscopeExporter`) and DOM-to-Markdown rendering (`AstrosoftMarkdownExporter`). Because `AstrosoftMarkdownExporter` is a pure DOM transformer with no access to `Horoscope` or `PlanetaryInfo`, all four new datasets are computed/extracted from existing engine objects in `HoroscopeExporter`, serialized to XML using constants in `XmlConsts`, and rendered to Markdown by `AstrosoftMarkdownExporter`.

```text
Core / Beans / Consts                   XML Serialization                Markdown Rendering
─────────────────────                   ─────────────────                ──────────────────
PlanetaryInfo.getPlanetRasi() ──┐
PlanetaryInfo.getDivChart(D9) ──┼──► HoroscopeExporter ──► XML ──► AstrosoftMarkdownExporter
Ashtavarga (SarvaAshtavarga)  ──┤    (XmlConsts tags)              (DOM feature-detection)
HousePACCalculator.calculateAll─┘
```

### Component Design

1. **XML Schema Extensions (`XmlConsts.java`)**
   Add `QName` constants in `XmlConsts.XML_NS`:
   *   `NAVAMSA_SIGN_TAG` (`Navamsa-Sign`)
   *   `NAVAMSA_DIGNITY_TAG` (`Navamsa-Dignity`)
   *   `SAV_TAG` (`SAV`)
   *   `CHANDRA_HOUSE_ANALYSIS_TAG` (`Chandra-House-Analysis`)
   *   `CHANDRA_HOUSE_TAG` (`Chandra-House`)
   *   `NATAL_HOUSE_TAG` (`Natal-House`)

2. **Metadata & Navamsa D-9 (`HoroscopeExporter.java`)**
   *   In `exportHoroscopeInfo`: emit `House System` (`Whole Sign (Rasi)`) and `Chart Grid Convention` (`South Indian (12-Sign Clockwise)`) via `writeInfoRow`. Null-guard `horoscope.getPlanetaryInfo()` and `getPlanetRasi()` before resolving `moonRasi` (`Planet.Moon`); emit `Chandra Lagna` (`moonRasi != null ? moonRasi.toString() : "—"`) and `Chandra Lagna Lord` (`(moonRasi != null && moonRasi.lord() != null) ? moonRasi.lord().toString() : "—"`).
   *   In `exportPlanetaryInfoWithProperties`: extract a shared helper `resolveNavamsaRasi(Planet p, EnumMap<Planet, Integer> navChart)` that returns `Rasi` for `navSign` in `1..12` (or `null`). Reuse it across `Navamsa-Sign`, `Navamsa-Dignity`, and `formatVargottama` (preserving `formatVargottama`'s existing `p == null || p.isAsc()` early return so `Ascendant` continues to emit `"—"`):
       *   `Navamsa-Sign`: `navRasi != null ? navRasi.toString() : "—"` (emits D-9 Lagna sign for `Ascendant` as well as planets).
       *   `Navamsa-Dignity`: `"—"` for `p == null || p.isAsc()`, and `formatDignity(p, navRasi)` for planets (which returns `"—"` for `Rahu`/`Ketu`).

3. **House SAV & Chandra Lagna Reference (`HousePACCalculator.java`, `HoroscopeExporter.java`)**
   *   In `HousePACCalculator.calculateAll(PlanetaryInfo pi, Rasi ascendant)`: return `Collections.emptyList()` when `pi == null || ascendant == null || pi.getPlanetRasi() == null` instead of a 12-element list of `null`s.
   *   In `HoroscopeExporter`: extract a small helper `writeCommonHousePacFields(HousePACData pac)` for the four shared elements (`Sign`, `Lord`, `Occupants`, `Aspects`), and keep two flat serialization loops:
       *   `exportHouseAnalysis(Horoscope)`: extract `EnumMap<Rasi, Integer> savMap` from `horoscope.getAshtaVarga().getAshtavarga(AshtavargaName.SarvaAshtavarga)` (null-guarding `getAshtaVarga()` and `savMap`). For each non-null `HousePACData`, emit `<House-PAC No="...">`, the 4 common elements, `Lord-House`, `Lord-Sign`, `Lord-Dignity`, `Classifications`, and `SAV` (lookup `savMap.get(pac.getRasi())`, falling back to `"—"` if null).
       *   `exportChandraHouseAnalysis(Horoscope, Rasi moonRasi)`: when `horoscope.getPlanetaryInfo() != null && moonRasi != null`, call `HousePACCalculator.calculateAll(horoscope.getPlanetaryInfo(), moonRasi)`. For each non-null `HousePACData`, emit `<Chandra-House No="...">`, the 4 common elements, and `Natal-House` (guarding `pac.getRasi() != null && natalAscRasi != null` before calling `pac.getRasi().bhava(natalAscRasi)`, falling back to `"—"`).
   *   In `export(Horoscope)`: resolve `moonRasi` (null-guarded) and invoke `exportChandraHouseAnalysis(horoscope, moonRasi)` right after `exportHouseAnalysis(horoscope)`.

4. **Backward-Compatible Markdown Rendering (`AstrosoftMarkdownExporter.java`)**
   *   `## 1. Horoscope Information`: Already iterates all `<Information>` children dynamically; new metadata rows render automatically.
   *   `## 2. Planetary Positions`: Replace the existing 3-way `if / else if / else` ladder over `hasExtendedProps` (`Dignity` present) and `hasHouseCols` (`House` present) with incremental column-group assembly over four independent DOM feature checks: base 5 columns (`Planet`, `Longitude`, `Rasi`, `NakshathraPada`, `JaiminiKaraka`) + Extended (`Retrograde`, `Combust`, `Dignity`, `Functional Status`, `Aspects`) + House (`House`, `House From Moon`, `Vargottama`) + Navamsa (`Navamsa-Sign` present -> `Navamsa Sign`, `Navamsa Dignity`).
   *   `## 4. House Analysis (PAC)`: Feature-detect `SAV` on the first `<House-PAC>` element. When present, append `SAV` as the rightmost column after `Classifications`. Legacy XMLs keep the existing 8-column table.
   *   `## 5. Chandra Lagna Reference`: If `<Chandra-House-Analysis>` is present and contains `<Chandra-House>` children, render `## " + (sectionNum++) + ". Chandra Lagna Reference\n\n"` using a dedicated 6-column block (`House from Moon | Rasi | Sign Lord | Occupants | Aspects Received | Corresponding Natal Lagna House`) reading attribute `No` and elements `Sign`, `Lord`, `Occupants`, `Aspects`, and `Natal-House`. Placing this section after `House Analysis (PAC)` preserves section numbers `1–4` and shifts subsequent sections (`Chart Notes`, `Varga Charts`, `Ashtavargas`, `Shadbalas & Strengths`, `Vimshottari Dasas`) by `+1` in newly exported Markdown files.

### PDF / XSLT Impact

`horoscope2pdf.xsl` is left untouched in v1. Existing `BatchHoroscopeExporterTest` verifies PDF generation succeeds without XSLT/FOP errors when the new XML elements are present.

## Alternatives Considered

### Alternative A: Compute New Markdown Fields Directly in `AstrosoftMarkdownExporter` Without XML Changes

*   **Pros**: Avoids touching `HoroscopeExporter.java` and `XmlConsts.java`.
*   **Cons**: `AstrosoftMarkdownExporter` operates solely on parsed XML DOM nodes and has no access to `Horoscope`, `PlanetaryInfo`, or `Ashtavarga`. Deriving `Navamsa Dignity`, `SAV`, and `Chandra Lagna Reference` in the Markdown layer would require re-implementing core astrological rules or parsing other Markdown/XML tables.
*   **Reason for Rejection**: XML (`HoroscopeExporter`) and Markdown (`AstrosoftMarkdownExporter`) must stay synchronized, and all calculations must come directly from Astrosoft2's core engine.

### Alternative B: Index `House SAV` by 1–12 House Number Instead of `Rasi`

*   **Pros**: Slightly simpler array indexing if houses were fixed.
*   **Cons**: Ashtavarga bindu arrays are keyed by zodiac sign (`Rasi`, starting at `Mesha`), whereas house numbers `1–12` rotate per Ascendant. House-index arithmetic risks off-by-one or rotation errors.
*   **Reason for Rejection**: Keying SAV lookups by `pac.getRasi()` on `EnumMap<Rasi, Integer>` eliminates rotation mismatches.

### Alternative C: Include `Lord Placed`, `Lord Dignity`, and `SAV` in `Chandra Lagna Reference`

*   **Pros**: Makes the Chandra Lagna table mirror every column of `House Analysis (PAC)`.
*   **Cons**: Doubles the width of the Chandra table with data already present in `House Analysis (PAC)` and `Planetary Positions`.
*   **Reason for Rejection**: Keep the Chandra Lagna Reference table to the 6-column layout (`House from Moon`, `Rasi`, `Sign Lord`, `Occupants`, `Aspects Received`, `Corresponding Natal Lagna House`) for v1 and revisit in a later iteration only if needed.

### Alternative D: Implement `Natural Karakas`, `Karako Bhava Nashaya`, and `Kartari` in v1

*   **Pros**: Moves all evaluation-protocol classifications into Astrosoft2 immediately.
*   **Cons**: Astrosoft2 has no house-karaka table, and `Planet.character()` leaves `Moon` as `UNKNOWN` and `Mercury` unconditionally benefic. Implementing these without explicit B.V. Raman rule definitions risks synthesizing unverified astrological logic.
*   **Reason for Rejection**: Defer to the Gemini Notebook evaluation protocol for v1 and verify against B.V. Raman baselines in `spec/DOMAIN_BASELINE.md` before adding any new astrological rules to Astrosoft2.

--------------------------------------------------------------------------------

## Non-Functional Requirements

*   **Backward Compatibility**: `AstrosoftMarkdownExporter` must detect `<Navamsa-Sign>`, `<SAV>`, and `<Chandra-House-Analysis>` in the XML DOM so legacy XML files (including `tests/charts/sample_chart_1_horoscope.xml`) render without blank columns or broken tables.
*   **Runtime & Build Compatibility**: All changes must compile on Java 21 (`build.xml` `release="21"`) and pass `ant test` without introducing external dependencies.
*   **No Silent Guessing**: Missing or non-applicable values (e.g., `Navamsa Dignity` for `Ascendant`, `Rahu`, and `Ketu`, or null `Ashtavarga`/`PlanetaryInfo`) must emit `"—"` (or `"None"` for empty lists), never invented values or empty XML tags.

--------------------------------------------------------------------------------

## Detailed Implementation Plan

### Target Files to Create/Modify

#### 1. `src/app/astrosoft/consts/XmlConsts.java` (Modify)

*   **Type / Scope**: XML Schema Constants (`app.astrosoft.consts`)
*   **Proposed Changes**: Add six `QName` constants in `XmlConsts.XML_NS`:
    *   `NAVAMSA_SIGN_TAG` (`"Navamsa-Sign"`)
    *   `NAVAMSA_DIGNITY_TAG` (`"Navamsa-Dignity"`)
    *   `SAV_TAG` (`"SAV"`)
    *   `CHANDRA_HOUSE_ANALYSIS_TAG` (`"Chandra-House-Analysis"`)
    *   `CHANDRA_HOUSE_TAG` (`"Chandra-House"`)
    *   `NATAL_HOUSE_TAG` (`"Natal-House"`)
*   **Rationale**: Provides strongly typed StAX element names shared by `HoroscopeExporter` when writing horoscope XML, with a distinct `<Chandra-House>` element so `<House-PAC>` keeps a single consistent schema.

#### 2. `src/app/astrosoft/core/HousePACCalculator.java` (Modify)

*   **Type / Scope**: Core PAC Calculation Engine (`app.astrosoft.core`)
*   **Proposed Changes**: In `calculateAll(PlanetaryInfo pi, Rasi ascendant)`, return `Collections.emptyList()` early when `pi == null || ascendant == null || pi.getPlanetRasi() == null`.
*   **Rationale**: Prevents returning a 12-element list of `null` entries when inputs are missing.

#### 3. `src/app/astrosoft/export/HoroscopeExporter.java` (Modify)

*   **Type / Scope**: XML Exporter (`app.astrosoft.export`)
*   **Proposed Changes**:
    *   **Metadata (`exportHoroscopeInfo`)**: Emit `House System` = `"Whole Sign (Rasi)"` and `Chart Grid Convention` = `"South Indian (12-Sign Clockwise)"` via `writeInfoRow`. Resolve `moonRasi` with full null guards (`horoscope.getPlanetaryInfo()`, `getPlanetRasi()`) and emit `Chandra Lagna` (`moonRasi` or `"—"`) and `Chandra Lagna Lord` (`moonRasi.lord()` or `"—"`).
    *   **Navamsa D-9 (`exportPlanetaryInfoWithProperties`)**: Extract `resolveNavamsaRasi(Planet p, EnumMap<Planet, Integer> navChart)` returning `Rasi` for `1..12` or `null`. Reuse it in `formatVargottama` (preserving `p == null || p.isAsc()` guard) and emit:
        *   `NAVAMSA_SIGN_TAG`: `navRasi != null ? navRasi.toString() : "—"` (covers both grahas and `Planet.Ascendant`).
        *   `NAVAMSA_DIGNITY_TAG`: `"—"` when `p == null || p.isAsc()`, otherwise `formatDignity(p, navRasi)` (which returns `"—"` for `Rahu`/`Ketu`).
    *   **House SAV & Chandra Lagna (`exportHouseAnalysis`, `exportChandraHouseAnalysis`, `export`)**:
        *   Extract `writeCommonHousePacFields(HousePACData pac)` to emit `SIGN_TAG`, `LORD_TAG`, `OCCUPANTS_TAG`, and `ASPECTS_TAG`.
        *   In `exportHouseAnalysis(Horoscope)`: retrieve `EnumMap<Rasi, Integer> savMap` from `horoscope.getAshtaVarga().getAshtavarga(AshtavargaName.SarvaAshtavarga)` (null-guarding `getAshtaVarga()`, `savMap`, `pac.getRasi()`, and `savMap.get(pac.getRasi())` with `"—"` fallback). Emit `SAV_TAG` in each `<House-PAC>` element.
        *   Add `exportChandraHouseAnalysis(Horoscope, Rasi moonRasi)`: when `horoscope.getPlanetaryInfo() != null && moonRasi != null`, call `HousePACCalculator.calculateAll(horoscope.getPlanetaryInfo(), moonRasi)` and serialize `<Chandra-House No="...">` elements inside `<Chandra-House-Analysis>` with `writeCommonHousePacFields(pac)` and `NATAL_HOUSE_TAG` (null-guarding `pac.getRasi()` and `horoscope.getAscendant()` before `bhava(...)`, fallback `"—"`).
        *   In `export(Horoscope)`: resolve `moonRasi` (null-guarded) and invoke `exportChandraHouseAnalysis(horoscope, moonRasi)` after `exportHouseAnalysis(horoscope)`.
*   **Rationale**: Emits all four pre-computed datasets from existing engine objects with explicit null-safety and clean schema separation.

#### 4. `src/app/astrosoft/export/AstrosoftMarkdownExporter.java` (Modify)

*   **Type / Scope**: XML-to-Markdown Converter (`app.astrosoft.export`)
*   **Proposed Changes**:
    *   **Planetary Positions**: Replace the `if / else if / else` ladder with incremental column-group assembly based on DOM feature detection on the first `<Planet-Position>` (`Dignity` -> Extended group, `House` -> House group, `Navamsa-Sign` -> Navamsa group with `Navamsa Sign` and `Navamsa Dignity`).
    *   **House Analysis (PAC)**: Feature-detect `SAV` on the first `<House-PAC>` element; when present, append `SAV` as the rightmost column after `Classifications`.
    *   **Chandra Lagna Reference**: After `House Analysis (PAC)`, look up `<Chandra-House-Analysis>` and its `<Chandra-House>` children. If non-empty, render `## " + (sectionNum++) + ". Chandra Lagna Reference\n\n"` with a dedicated 6-column block (`House from Moon | Rasi | Sign Lord | Occupants | Aspects Received | Corresponding Natal Lagna House`) reading attribute `No` and elements `Sign`, `Lord`, `Occupants`, `Aspects`, and `Natal-House`.
*   **Rationale**: Surfaces all new XML fields in Markdown, preserves backward-compatible layouts for legacy XML files lacking the new tags, avoids combinatorial branching, and keeps sections `1–4` numbered unchanged (shifting subsequent sections by `+1` for new exports).

#### 5. `src/app/astrosoft/core/test/BatchHoroscopeExporterTest.java` (Modify)

*   **Type / Scope**: Integration & CLI Regression Test (`app.astrosoft.core.test`)
*   **Proposed Changes**:
    *   Update the exact `Planetary Positions` Markdown header assertion (line 291) to include `Navamsa Sign | Navamsa Dignity |`.
    *   Add assertions verifying `House System`, `Chart Grid Convention`, `Chandra Lagna`, `Chandra Lagna Lord`, `SAV` in `House Analysis (PAC)`, `## 5. Chandra Lagna Reference` with 12 `<Chandra-House>` rows and `Natal-House` mapping, and `Ascendant` having its D-9 sign in `Navamsa Sign` and `"—"` in `Navamsa Dignity`.
    *   Keep the existing `Files.size(outDir.resolve("c1.pdf")) > 1000` assertion to confirm PDF generation still succeeds without XSLT/FOP errors.
*   **Rationale**: Validates the end-to-end `.ash` -> XML -> Markdown -> PDF pipeline against the updated schema.

#### 6. `src/app/astrosoft/core/test/AstrosoftMarkdownExporterTest.java` (Modify)

*   **Type / Scope**: Unit & Golden Characterization Test (`app.astrosoft.core.test`)
*   **Proposed Changes**:
    *   Keep `testHoroscopeExportAndXmlEquivalence` running against the legacy `tests/charts/sample_chart_1_horoscope.xml` fixture and assert that `Navamsa Sign`, `SAV`, and `Chandra Lagna Reference` are *not* emitted for legacy XMLs (backward-compatibility characterization).
    *   In `testAllSampleHoroscopesBatch`, assert that newly generated XMLs contain `<Navamsa-Sign>`, `<Navamsa-Dignity>`, `<SAV>`, `<Chandra-House-Analysis>`, and `<Chandra-House>`, and that the resulting Markdown contains the corresponding columns and `## 5. Chandra Lagna Reference` section while `verifyXmlEquivalence` continues to pass.
*   **Rationale**: Verifies both legacy XML backward compatibility and full XML-to-Markdown equivalence for newly exported charts.

#### 7. `src/app/astrosoft/export/README.md` (Modify)

*   **Type / Scope**: Package Documentation (`app.astrosoft.export`)
*   **Proposed Changes**: Document the `Chandra-House-Analysis` (`<Chandra-House>`) and `Navamsa-Sign`/`SAV` XML-to-Markdown DOM feature-detection invariant.
*   **Rationale**: Keeps `app.astrosoft/export/README.md` aligned with `AGENTS.md` documentation ownership rules for cross-layer/export invariants.

### Verification Plan

*   **Compilation/Build**: `ant compile` (Java 21 `release="21"` in `build.xml`).
*   **Targeted Export Tests**:
    *   `ant test -Dtestcase=app.astrosoft.core.test.AstrosoftMarkdownExporterTest`
    *   `ant test -Dtestcase=app.astrosoft.core.test.BatchHoroscopeExporterTest`
*   **Full Regression Suite**: `ant test` (all unit and regression suites must pass with `failonerror="true"`).
*   **Drift Check**: Confirm `horoscope2pdf.xsl` remains untouched and all `tests/` inputs remain anonymized and self-contained.

--------------------------------------------------------------------------------

*Drafted with EGM*
