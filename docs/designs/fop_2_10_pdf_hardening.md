# Apache FOP 2.10 Upgrade & XSL-FO Layout Hardening

* **Author:** dnukum
* **Status:** Proposed
* **Date:** 2026-12-08

--------------------------------------------------------------------------------

## Overview

Upgrade Astrosoft's PDF generation engine from Apache FOP 0.93 (`lib/fop.jar`, built 2007) to Apache FOP 2.10, update `FOPTransformer.java` for the FOP 2.x API, apply layout fixes across the XSL-FO stylesheets in `resources/export/`, and add automated FOP event and Area Tree regression tests to `ant test`. This keeps Horoscope, Muhurta, Panchang, and Compatibility on a single unified `XML -> XSLT -> PDF` pipeline.

## The Problem

* **Outdated Rendering Engine:** `lib/fop.jar` is Apache FOP 0.93 (2007), which has incomplete XSL-FO 1.1 support for `keep-together.within-column`, `span="all"`, and `MinOptMax` row-height constraints, and is not maintained for Java 21 LTS.
* **Visible PDF Layout Defects:** Generated PDFs exhibit split Varga charts across columns, `"Varga Charts"` title collision into Column 2, orphaned `"Sthanabala"` section titles, `"Mercury"`/`"Jupiter"` and `"BhavaAdhipathiBala"`/`"BhavaDigBala"` header collisions, `"SarvaAshtavarga"` border crowding, split Vimshottari `Sub-Dasa` tables and column drift, and planet symbols running together without spaces when 10 or more planets occupy a single house.
* **FOP Console Warnings & Lack of Regression Gate:** Exporting PDFs emits `LineBreakingAlgorithm` overflow, `TableContentLayoutManager` `MinOptMax`, and `StaticContentLayoutManager` warnings, with no automated test in `ant test` catching PDF layout regressions.

## Goals

* Replace Apache FOP 0.93 with Apache FOP 2.10 and its minimal required runtime JARs in `lib/` (and `.classpath`) without breaking `ant compile`, `ant test`, or `ant deploy` (`bin/AstroSoft.jar`).
* Achieve **zero** Apache FOP `WARN`, `ERROR`, or `FATAL` events across Horoscope, Muhurta, Panchang, and Compatibility PDF exports.
* Eliminate all observed PDF defects: table/cell text clipping, split charts/Dasa tables across columns or pages, orphaned section titles, crowded-house symbol concatenation, and page/column width overflows.
* Add automated PDF regression tests in `ant test` using FOP `EventListener` and FOP's built-in Area Tree XML (`MIME_FOP_AREA_TREE`) to verify zero warnings, page counts, non-split blocks, and text integrity.

## Non-Goals

* Rewriting the XSL-FO stylesheets in `resources/export/` into HTML/CSS (OpenHTMLtoPDF) unless FOP 2.10 proves unable to resolve the layout defects with zero `WARN`/`ERROR` events.
* Supporting non-English / Tamil PDF rendering (English PDFs only).
* Changing the XML schema or Markdown export (`AstrosoftMarkdownExporter.java`) behavior.

## Open Questions (Resolved)

* **Exact Minimal JARs:** Resolved in Technical Plan §2 and Detailed Implementation §1 using the Apache FOP 2.10 runtime JARs (`fop-core`, `fop-events`, `fop-util`, `xmlgraphics-commons`, `fontbox`, `pdfbox-io`, `commons-io`, `commons-logging`, `avalon-framework-api`/`impl`), excluding JDK-conflicting XML/XSLT JARs (`xml-apis*`, `xercesImpl*`, `xalan*`, `serializer*`) and omitting `batik-*` unless FOP 2.10 startup SPI requires it.
* **Strict FO Validation in FOP 2.10:** FOP 2.10 enables `strictValidation = true` by default; all unitless lengths, invalid properties (`border-collapse` on `fo:table-body`, `padding-before` on `<fo:page-number/>`), and missing `<fo:table-column>` declarations are fixed across all affected stylesheets.

## Critical User Journeys (CUJs)

### CUJ 1: Export Horoscope / Muhurta PDF
* **Given**: An opened or batch-loaded Horoscope or Muhurta chart (`.ash` / `.muh`), including worst-case long strings (`NakshathraPada`, `BhratruKaraka`, `BhavaAdhipathiBala`, `SarvaAshtavarga`, `ChaturVimshamsa`, or 10+ planets in a single `Hora` house).
* **When**: The user exports to PDF via `PrintDialog` or `BatchHoroscopeCli --format pdf`.
* **Then**: A valid multi-page PDF is generated with **zero** FOP warnings, no clipped or colliding headers, no split Varga charts or `Sub-Dasa` tables, no orphaned section titles, and properly aligned 3-column Vimshottari Dasa pages.

### CUJ 2: Export Panchang & Compatibility PDFs
* **Given**: A monthly Panchang or Compatibility (Marriage Match, `.asc`) dataset.
* **When**: The user exports to PDF.
* **Then**: Panchang landscape tables and Compatibility Info/Chart/Kuta/Dosha sections render within their page bounds with **zero** FOP warnings (`static-content overflows` or missing `<fo:table-column>` warnings).

### CUJ 3: Automated PDF Regression Gate & Distribution Packaging (`ant test`, `ant deploy`)
* **Given**: Self-contained anonymized `.ash`, `.muh`, `.asc`, and Panchang test fixtures in `tests/`.
* **When**: A developer runs `ant test` and `ant deploy`.
* **Then**: `ant test` exports PDFs and FOP Area Tree XML (`MIME_FOP_AREA_TREE`) using `FOPTransformer`, asserts zero `EventSeverity.WARN`/`ERROR`/`FATAL` events, verifies page counts and key text/break integrity without extra `pdfbox` JARs, and `ant deploy` packages a working `bin/AstroSoft.jar`.

## Technical Plan (Architecture)

### 1. Data Flow & Engine Upgrade
The existing `XML -> XSLT -> FOP -> PDF` pipeline remains unified across Horoscope, Muhurta, Panchang, and Compatibility (legacy filename prefix `compactibility*.xsl`), with `lib/fop.jar` (0.93) and its 2007 transitive JARs replaced by Apache FOP 2.10.

```text
Horoscope / Muhurta / PanchangList / Compatibility
        |
        v (AbstractExporter / HoroscopeExporter / PanchangExporter / CompatibilityExporter)
   XML File (.xml)
        |
        v (FOPTransformer + FopFactory 2.10 + FOUserAgent EventListener)
XSLT 1.0 Stylesheets (resources/export/*.xsl)
        |
        v (Apache FOP 2.10 Layout & PDF / Area Tree Renderer)
   PDF Output (.pdf)  [+ MIME_FOP_AREA_TREE in ant test]
```

### 2. Dependency Boundary & Java 21 JPMS Guard (`lib/`, `.classpath`, `build.xml`)
* `build.xml` places every `lib/*.jar` on a single flat classpath (`<include name="*.jar" />`) for `compile`, `test`, `deploy` (`Class-Path` manifest in `bin/AstroSoft.jar`), and `release`.
* Replace the 6 FOP 0.93 JARs (`fop.jar`, `avalon-framework-4.2.0.jar`, `batik-all-1.6.jar`, `commons-io-1.1.jar`, `commons-logging-1.0.4.jar`, `xmlgraphics-commons-1.1.jar`) with FOP 2.10's modular runtime JARs (`fop-core-2.10.jar`, `fop-events-2.10.jar`, `fop-util-2.10.jar`, `xmlgraphics-commons-2.10.jar`, `fontbox-3.0.3.jar`, `pdfbox-io-3.0.3.jar`, `commons-io-2.16.1.jar`, `commons-logging-1.3.0.jar`, `avalon-framework-api-4.3.1.jar`, `avalon-framework-impl-4.3.1.jar`).
* **Explicit exclusions:** Do **not** copy `xml-apis*`, `xercesImpl*`, `xalan*`, or `serializer*` from the FOP 2.10 distribution into `lib/`, as they trigger JDK 21 `java.xml` split-package errors (`org.w3c.dom`). Do **not** include both `fop-2.10.jar` and `fop-core-2.10.jar`. Add `batik-*` only if `FopFactory` runtime SPI initialization throws `NoClassDefFoundError`. Verify `commons-io`/`commons-logging` compatibility with `hibernate3.jar`, `jxl.jar`, and `suntimes.jar` during `ant test` and `ant deploy`.

### 3. Java API & Event/Area-Tree Verification Hook (`FOPTransformer.java`)
* Use a deterministic absolute base URI (`URL root = FOPTransformer.class.getResource("/");` when `root != null && "file".equals(root.getProtocol())` use `root.toURI()`, otherwise fall back to `Paths.get(".").toAbsolutePath().normalize().toUri()`), since English XSL-FO templates load no external image/font files and `bin/AstroSoft.jar` may return `null` or a `jar:` URI for `getResource("/")`.
* Construct a fresh `FOUserAgent` per export (`fopFactory.newFOUserAgent()`). Add `exportToPDF(String xmlFile, String xslFile, String pdfFile, EventListener listener)` calling `userAgent.getEventBroadcaster().addEventListener(listener)` (when non-null) and `fopFactory.newFop(MimeConstants.MIME_PDF, userAgent, out)`; have the 3-arg `exportToPDF` delegate with `null`.
* Add a package-private helper `exportToAreaTree(String xmlFile, String xslFile, OutputStream out, EventListener listener)` using `MimeConstants.MIME_FOP_AREA_TREE` so `ant test` can parse `<page>` counts and extracted text directly from FOP without shipping `pdfbox-3.0.x.jar`.

### 4. Structural XSL-FO Invariants (`resources/export/*.xsl`)
* **Page-Master Width Budgets (`page-layouts.xsl`):** Keep all `SimplePage` tables within `490pt` (`<= 493.23pt` usable width), `TwoColumnPage` charts within `229pt` (`<= 234.11pt` column width), `ThreeColumnPage` Dasa tables within `145pt` (`<= 147.74pt` column width), and `LandscapePage` Panchang tables/headers/footers within `760pt` (`<= 762.52pt`).
* **Strict FO & Explicit Columns:** Remove all unitless lengths and invalid FO attributes, and add explicit `<fo:table-column>` declarations on every `table-layout="fixed"` table.
* **Keep/Break Rules:** Add `keep-with-next.within-page="always"` on all section/table titles, `keep-together.within-column="always"` on charts and `Sub-Dasa` blocks, `<fo:block span="all">` on `"Varga Charts"` and `Major-Dasa` titles (eliminating `57pt`/`49pt` spacer hacks), and `break-before="column"` / `break-before="page"` for deterministic multi-column pagination.
* **Crowded Chart Houses (`>= 10` Planets):** Replace raw text concatenation in `chart-template.xsl` with a `Planet[position() mod 3 = 1]` grid using scaled font/padding so 4 rows fit inside a single `House` cell.
* **Fallback Threshold:** If FOP 2.10 still fails strict validation or layout after applying these fixes, fall back to Alternative A (OpenHTMLtoPDF) rather than re-tuning FOP 0.93.

## Alternatives Considered

### Alternative A: Java Model -> XHTML -> OpenHTMLtoPDF + PDFBox 3
* **Pros:** Supports CSS `table-layout: auto` (automatic content-based column sizing), CSS Paged Media (`@page` margin boxes, `page-break-inside: avoid`), fast browser previewing of HTML/CSS templates, and bundles PDFBox 3 for automated test inspection.
* **Cons:** Requires rewriting the Horoscope, Muhurta, and Panchang XSL-FO stylesheets into Java XHTML builders, and requires maintaining two PDF engines (`openhtmltopdf` + FOP 0.93) until Compatibility is migrated later.
* **Reason for Rejection:** Upgrading Apache FOP from 0.93 to 2.10 reuses all existing XSL-FO stylesheets across Horoscope, Muhurta, Panchang, and Compatibility with lower upfront code churn; OpenHTMLtoPDF remains the fallback if FOP 2.10 proves blocked.

### Alternative B: Raw PDFBox + `Graphics2D` (`PdfBoxGraphics2D`)
* **Pros:** Minimal JAR footprint (`pdfbox`, `fontbox`, `pdfbox-io`, `pdfbox-graphics2d`) and exact coordinate control for South/North Indian vector charts.
* **Cons:** Requires implementing multi-page table pagination, word wrapping, repeating table headers, and orphan/widow control from scratch in Java.
* **Reason for Rejection:** High Java maintenance cost compared to reusing the existing XML + XSLT + FOP pipeline.

### Alternative C: Markdown-to-PDF (Piggybacking on `AstrosoftMarkdownExporter`)
* **Pros:** Reuses existing `.md` output generated by `AstrosoftMarkdownExporter.java`.
* **Cons:** Markdown lacks `colspan`/`rowspan` for 4x4 South Indian charts, multi-column Dasa/Varga flows, `@page` running headers/footers, and `page-break-inside: avoid`, while still requiring a Markdown parser plus HTML-to-PDF engine.
* **Reason for Rejection:** `.md` output is tailored for LLM consumption, not print layout.

## Detailed Implementation

1. **Upgrade Apache FOP 0.93 -> 2.10 Dependencies (`lib/`, `.classpath`, `build.xml`):**
   * **Delete legacy 0.93 JARs from `lib/`:** `fop.jar`, `avalon-framework-4.2.0.jar`, `batik-all-1.6.jar`, `commons-io-1.1.jar`, `commons-logging-1.0.4.jar`, `xmlgraphics-commons-1.1.jar`.
   * **Add FOP 2.10 JARs to `lib/`:** `fop-core-2.10.jar`, `fop-events-2.10.jar`, `fop-util-2.10.jar`, `xmlgraphics-commons-2.10.jar`, `fontbox-3.0.3.jar`, `pdfbox-io-3.0.3.jar`, `commons-io-2.16.1.jar`, `commons-logging-1.3.0.jar`, `avalon-framework-api-4.3.1.jar`, `avalon-framework-impl-4.3.1.jar` (excluding `xml-apis*`, `xercesImpl*`, `xalan*`, `serializer*`, and omitting `batik-*` unless `FopFactory` SPI startup requires it).
   * **Update `.classpath`:** Replace the 6 legacy FOP 0.93 `<classpathentry kind="lib" .../>` entries (line 19 `commons-logging-1.0.4.jar` and lines 29–33, preserving lines 20–28) with the new `lib/` JARs.
   * **Verify `build.xml`:** Confirm wildcard `<include name="*.jar" />` wires the new JARs into `compile`, `test`, `deploy` (`bin/AstroSoft.jar` `Class-Path`), and `release`.

2. **Update FOP Integration & Add Event/Area-Tree Hooks (`src/app/astrosoft/export/FOPTransformer.java`):**
   * Replace `FopFactory.newInstance()` with `FopFactory.newInstance(resolveBaseUri())` (checking `URL root = FOPTransformer.class.getResource("/");` for `root != null && "file".equals(root.getProtocol())` -> `root.toURI()`, else `Paths.get(".").toAbsolutePath().normalize().toUri()`).
   * Add `exportToPDF(String xmlFile, String xslFile, String pdfFile, EventListener listener)` creating `FOUserAgent userAgent = fopFactory.newFOUserAgent()`, attaching `userAgent.getEventBroadcaster().addEventListener(listener)` when `listener != null`, and creating `fopFactory.newFop(MimeConstants.MIME_PDF, userAgent, out)`. Have the 3-arg `exportToPDF` delegate with `null`.
   * Add package-private `exportToAreaTree(String xmlFile, String xslFile, OutputStream out, EventListener listener)` rendering `MimeConstants.MIME_FOP_AREA_TREE`.
   * Remove dead hardcoded `C:/AstroSoft/export/...` `test()` and `main()` methods (lines 54–60).

3. **Fix Horoscope Top-Level & Info Templates (`resources/export/horoscope2pdf.xsl`, `horoscope-info-template.xsl`, `info-template.xsl`):**
   * **`resources/export/horoscope2pdf.xsl`:** Change the Page 1 (first `SimplePage` sequence, lines 28–55) side-by-side `Rasi` + `Navamsa` `<fo:table>` from `width="500pt"` to `width="490pt"` (`2 x 245pt` `<fo:table-column>`s), and remove the `<fo:block>` wrapper around `<xsl:apply-templates select="Vimshottari-Dasas" />` (lines 120–122) so `DASA TITLE` `<fo:block span="all">` is a direct child of `<fo:flow>`.
   * **`resources/export/horoscope-info-template.xsl`:** Change outer `500pt` tables to `490pt`, add `keep-with-next.within-page="always"` on the title table, update line 21 `<fo:table-cell>` from `width="300pt" padding-left="100pt"` to `width="490pt" padding-left="75pt"` (removing the `300pt` constraint), and add `pt` to unitless attributes.
   * **`resources/export/info-template.xsl`:** Widen Horoscope info table to `340pt` with `<fo:table-column column-width="120pt"/>` and `<fo:table-column column-width="220pt"/>`, Compatibility info table (`200pt`) with `<fo:table-column column-width="90pt"/>` and `<fo:table-column column-width="110pt"/>`, and add `keep-together.within-page="always"` on `<fo:table-row>`.

4. **Fix Planetary & Bhava Position Tables (`resources/export/planet-pos-template.xsl`, `bhava-pos-template.xsl`):**
   * **`resources/export/planet-pos-template.xsl`:** Change table widths from `500pt` to `490pt`, add `keep-with-next.within-page="always"` on the title table, add `pt` to unitless `margin-top`/`padding-*`, and rebalance the 10 `<fo:table-column>`s to `42pt, 50pt, 44pt, 72pt, 65pt, 45pt, 37pt, 48pt, 50pt, 37pt` with `padding-left="2pt" padding-right="2pt"`.
   * **`resources/export/bhava-pos-template.xsl`:** Change table widths from `500pt` to `490pt`, add `keep-with-next.within-page="always"` on the title table, add `pt` to unitless attributes, and add 6 `<fo:table-column>`s (`50pt, 85pt, 90pt, 90pt, 90pt, 85pt`).

5. **Fix South Indian Charts & Varga Pages (`resources/export/chart-template.xsl`, `varga-chart-template.xsl`):**
   * **`resources/export/chart-template.xsl`:** Add `keep-together.within-column="always"` on the outer `<fo:table>`, add 4 `<fo:table-column column-width="56pt"/>`, set outer `width="224pt"` (`229pt` rendered with `border-separation="1pt"`), update **both** outer `<fo:table-cell>` (L59) and inner `<fo:table>` (L61) to `width="56pt" height="48pt"`, add 3 `<fo:table-column>`s (`18pt, 20pt, 18pt`) to the inner `House` table, remove hardcoded `width="60pt"`/`height="50pt"` on the center cell (L26), set `padding-top="40pt"` and `font-size="9.5pt"` on `@Name`. For `House`: handle `count(Planet) = 0` with an empty row, and replace `<xsl:otherwise>` (`count(Planet) >= 10`) with a `Planet[position() mod 3 = 1]` loop invoking `<xsl:apply-templates select="..." mode="compact"/>` (emitting empty `<fo:table-cell><fo:block/></fo:table-cell>` fillers when `following-sibling::Planet[1]` or `[2]` is absent), where `mode="compact"` on `Planet` uses `font-size="6.5pt"` and `padding-top="1pt"` (4 rows = `~36pt <= 48pt`).
   * **`resources/export/varga-chart-template.xsl`:** Replace the `500pt` title `<fo:table>` with `<fo:block span="all" font-weight="700" font-size="12pt" text-align="center" space-before="10pt" space-after="10pt" keep-with-next.within-page="always">Varga Charts</fo:block>`, wrap each chart in `<fo:block keep-together.within-column="always" space-before="10pt" space-after="10pt">`, and remove all hardcoded `margin-top="57pt"` spacers.

6. **Fix Ashtavarga Tables (`resources/export/ashtavarga-template.xsl`):**
   * Add `keep-with-next.within-page="always"` on the `Ashtavarga` title `<fo:block>`. Set outer columns to `122pt, 122pt, 122pt, 124pt` (`490pt`).
   * Set `av:Chart` to 4x `<fo:table-column column-width="29pt"/>` (`121pt` with `border-separation="1pt"`), center `av:House` (`width="29pt"`, `text-align="center"`, `padding-left="0pt"`, `padding-top="5pt"`, `padding-bottom="5pt"`, removing `height="22pt"`/`44pt`), and set center `@Name` to `font-size="6.5pt"`.
   * Size `Gunaharas` (bindu reduction summary) to `118pt` (`<fo:table-column column-width="78pt"/>`, `<fo:table-column column-width="40pt"/>`) with `space-before="8pt" space-after="8pt"`.

7. **Fix Shadbala & Bhavabala Tables (`resources/export/shadbala-template.xsl`):**
   * Keep `table-header-row-template.xsl` and `table-row-template.xsl` untouched and parameter-free for other callers (`bhava-pos-template.xsl`, `kuta-template.xsl`, `dosha-template.xsl`).
   * Change all 8 tables in `shadbala-template.xsl` from `500pt` to `490pt`, add `keep-with-next.within-page="always"` on all 4 title tables, add `pt` to unitless attributes, move `border-collapse="collapse"` off `<fo:table-body>`, inline header/body cells preserving `border-color`/`border-style`/`font-family="sans-serif"` while overriding `font-size="8pt"` (headers) / `"8.5pt"` (body) and `padding-left="3pt" padding-right="2pt"` for `Shadbala`/`Sthanabala`/`Kalabala` (`90pt + 8x44pt + 48pt = 490pt`), and rebalance `Bhavabala` (`34pt, 52pt, 88pt, 70pt, 78pt, 74pt, 47pt, 47pt = 490pt` with `7.5pt` bold headers).

8. **Fix Vimshottari Dasas (`resources/export/vimdasa-template.xsl`):**
   * Replace `<xsl:for-each select="Major-Dasa"><xsl:apply-templates select="." /></xsl:for-each>` with `<xsl:apply-templates select="Major-Dasa" />`. Do **not** wrap `Major-Dasa` in an outer `<fo:block>`.
   * Remove the two `49pt` spacer tables and `padding-top="25pt"`; render `DASA TITLE` as `<fo:block span="all" font-weight="700" font-size="10pt" text-align="center" space-after="8pt" keep-with-next.within-column="always">` (with `break-before="page"` when `position() > 1` directly on this `DASA TITLE` `<fo:block span="all">` so it is a direct child of `<fo:flow>`) and flow `Sub-Dasa[1..9]` sequentially with `break-before="column"` on `Sub-Dasa[4]` and `Sub-Dasa[7]`.
   * Wrap each `Sub-Dasa` (title + table) in `<fo:block keep-together.within-column="always">`. Reduce `160pt` tables to `145pt` (`< 147.74pt`), add `<fo:table-column column-width="145pt"/>` on the title table and `41pt, 52pt, 52pt` on the data table, use `8pt` bold headers and `7.5pt` body text, move `border-collapse` off `<fo:table-body>`, and add `pt` units.

9. **Fix Panchang & Compatibility Templates (`resources/export/panchang-template.xsl`, `panchang-header-footer-template.xsl`, `compactibility2pdf.xsl`, `compactibility-info-template.xsl`, `compactibility-chart-template.xsl`, `kuta-template.xsl`, `dosha-template.xsl`):**
   * **`panchang-header-footer-template.xsl`:** Change both `785pt` tables to `760pt`, add `<fo:table-column>`s (`340pt, 400pt, 20pt` header; `740pt, 20pt` footer), remove `padding-before="20pt"` from `<fo:page-number/>`, and move `padding-top="5pt"` from `<fo:table>` to `<fo:table-cell>`.
   * **`panchang-template.xsl`:** Scale the `785pt` table and 12 `<fo:table-column>`s to `760pt` (`43, 48, 92, 73, 43, 73, 73, 43, 43, 73, 78, 78`).
   * **`compactibility2pdf.xsl`, `compactibility-info-template.xsl`, `compactibility-chart-template.xsl`, `kuta-template.xsl`, `dosha-template.xsl`:** Scale `500pt` tables to `490pt`, remove `padding-left="20pt"`/`"40pt"` on `fo:table`, add `keep-with-next.within-page="always"` on titles, and add `<fo:table-column>`s (`245pt, 245pt` on `compactibility2pdf.xsl` info wrapper; `95pt, 395pt` outer + `140pt, 80pt, 80pt` inner on `kuta-template.xsl` and `dosha-template.xsl`).

10. **Add Automated FOP Event & Area Tree Regression Tests (`src/app/astrosoft/export/test/PdfExportRegressionTest.java`, `build.xml`):**
    * **Test class:** Create `PdfExportRegressionTest` exercising `Horoscope` (`tests/charts/sample_chart_1.ash`..`sample_chart_4.ash`, `tests/options/rahu_cusp_aries_taurus.ash`), `Muhurta`, `Panchang` (programmatic `Panchang` monthly export), `Compatibility` (programmatic `Boy`+`Girl` from `sample_chart_1.ash` + `sample_chart_2.ash`), and a synthetic/programmatic 10-planet `Hora` chart.
    * **Assertions:** Run both `FOPTransformer.exportToPDF(..., listener)` and `FOPTransformer.exportToAreaTree(..., listener)`: assert zero `EventSeverity.WARN`/`ERROR`/`FATAL` events, non-empty `%PDF-` output, `Area Tree` `<page>` count > 0, no orphaned section titles (`Sthanabala`, `Ashtavarga`), and all expected section/chart labels present.
    * **`build.xml` wiring:** Move the default `<property name="testcase" value="app.astrosoft.ui.test.LegacyScreensRegressionTest" />` out of top-level into a `test-init` target after `<condition property="has.custom.testcase"><isset property="testcase"/></condition>`, add `<target name="test-pdf" depends="build,test-init" unless="has.custom.testcase">` invoking `JUnitCore` on `app.astrosoft.export.test.PdfExportRegressionTest`, and make `test` depend on `test-pdf` (so plain `ant test` runs both `LegacyScreensRegressionTest` and `PdfExportRegressionTest`, while `ant test -Dtestcase=<fqcn>` skips `test-pdf` and runs only `${testcase}`). Run `ant test` and `ant deploy` to update `bin/AstroSoft.jar`.
