# Implementation Specification: Headless Batch Horoscope Exporter CLI (Phase 1)

> **Parent Proposal:** [BATCH_HOROSCOPE_AND_RESEARCH_SUITE.md](BATCH_HOROSCOPE_AND_RESEARCH_SUITE.md)
> **Target Repository:** Astrosoft (Java 21 LTS, Ant `build.xml`)
> **Target Platforms:** macOS and Windows
> **Status:** Post-EGM Review (All Blockers & Major findings from `egm-codebase-details`, `egm-implementation-readiness`, `egm-design`, and `egm-zoom-out` resolved)
> **Audience:** Implementing engineer or coding LLM. Every class, method signature, CLI flag, XML element, Markdown table column, error-handling rule, and verification test is specified without ambiguity.

---

## 1. Scope & Non-Goals

### In Scope
1. **Headless Batch Horoscope Exporter Service (`app.astrosoft.export.BatchHoroscopeExporter`)**:
   - Single-threaded, UI-independent batch engine using Java 21 `record`s (`BatchExportConfig`, `BatchExportSummary`, `FailureRecord`) reusable by both the CLI and a future Swing `Batch Export...` dialog.
2. **CLI Entry Point (`app.astrosoft.export.BatchHoroscopeCli`) & `AstroSoft.main` Routing**:
   - Invocable via `java -jar bin/AstroSoft.jar --batch ...` (and directly via `BatchHoroscopeCli.main`) with **zero AWT/Swing initialization** (lazy-initializing `AstroSoft.bounds` and setting `java.awt.headless=true` before any UI class loads).
3. **In-Memory Preference Overrides & Listener Cleanup (`app.astrosoft.pref.AstrosoftPref`, `AbstractExporter`)**:
   - Deterministic CLI defaults (`ENGLISH`, `LAHARI`, `MEAN`) with optional CLI overrides (`--ayanamsa`, `--rahu-node`) that **never** mutate or flush disk preferences.
   - Refactor `AbstractExporter.export2Xml(...)` to use in-memory language override (`ENGLISH`) instead of calling disk-mutating `pref.setLanguage(...)`.
   - Add `removePreferenceChangeListener(...)` to `AstrosoftPref` and unregister every `Horoscope` in `finally` to prevent heap retention across 200k-chart batches.
4. **Synchronous Multi-Format Export & Resource Safety (`AstrosoftExporter`, `AbstractExporter`, `HoroscopeExporter`, `FOPTransformer`, `Horoscope`)**:
   - Extract `AstrosoftExporter.exportSync(...)` (no per-chart `Thread` spawning; remove `tempXml.deleteOnExit()` heap leak; downgrade per-file `log.info(...)` to `log.fine(...)`).
   - Close underlying `BufferedWriter`/`FileWriter` in `finally` inside `AbstractExporter`/`HoroscopeExporter` to prevent macOS `Too many open files` descriptor leaks.
   - Propagate exceptions (instead of swallowing them), fix `FOPTransformer`'s `out.close()` NPE in `finally`, delete partial output files on error, and null-guard `horoscope.getShadBala()` for pre-1900 charts.
   - Close `FileInputStream` safely in `Horoscope.createFromFile(...)` and provide a read-only `createFromFileReadOnly(String)` (or guard `saveToFile`) so batch reads never mutate legacy `.ash` files on disk.
5. **Additive XML & Markdown Export Enrichments (`HoroscopeExporter`, `AstrosoftMarkdownExporter`, `XmlConsts`, `planet-pos-template.xsl`)**:
   - **128-bit Privacy-Preserving Chart ID** (`ChartId` attribute on `<Horoscope>` + `Chart ID` row in `<Horoscope-Information>` / Markdown; RFC 4122 UUID v5 / SHA-256 derived).
   - Per-planet `<House>` (`1..12`), `<House-From-Moon>` (`1..12`), and `<Vargottama>` (`Yes`/`No`) in XML and Markdown, while keeping `planet-pos-template.xsl` on its existing 10 PDF columns so the `500pt` PDF layout does not overflow.
   - New `<House-Analysis>` (House `1..12` PAC table) reusing `HousePACCalculator`.
   - Additive `<Horoscope-Information>` metadata: `Chart ID`, `Ayanamsa Name`, `Rahu Node`, `Sex`, `Latitude`, `Longitude`, `TimeZone`, and `<Chart-Notes>` (when notes are present).
   - Locale-safe ISO-8601 `startIso` / `endIso` attributes on `<Major-Dasa>` and `<Sub-Dasa>` in XML.
6. **JUnit Test Suite (`BatchHoroscopeExporterTest`)**:
   - Comprehensive headless tests runnable via `ant test -Dtestcase=app.astrosoft.core.test.BatchHoroscopeExporterTest`.

### Out of Scope (Deferred)
- Classical Yoga detection (deferred to a separate modern Yoga detector).
- Persisting a `ChartId` into the `.ash` file XML schema itself (separate future Astrosoft feature; Phase 1 reads `ChartId` if already present in `.ash` and falls back to generating one at export time without modifying `.ash` files).
- Database ingestion / PostgreSQL / Text-to-SQL (Phase 2 & 3 standalone product).
- Swing UI `File -> Batch Export...` dialog.
- Linux-specific packaging/testing (macOS and Windows only).
- `--chart-style` (pure Swing UI preference; has no effect on XML/MD/PDF) and `--lang` (XML/MD/PDF export schema is standardized on English).
- Batch export of `.muh` (Muhurta) or `.asc` (Compatibility) files.

---

## 2. Entry Point & CLI Contract

### 2.1 Zero-AWT Startup & `AstroSoft.main` Routing (`src/app/astrosoft/ui/AstroSoft.java`)
1. **Fix `AstroSoft.<clinit>` AWT hazard (`AstroSoft.java:153`):**
   - `bounds` uses lazy initialization (`private static Rectangle bounds;` with `getScreenBounds()`) across all call sites (`AstroSoft.java:214, 854, 2051`).
2. **Route CLI invocations at the top of `AstroSoft.main(String[] args)`:**
   - Before any LookAndFeel or Swing code:
     ```java
     if (BatchHoroscopeCli.isCliInvocation(args)) {
         System.setProperty("java.awt.headless", "true");
         int exitCode = BatchHoroscopeCli.run(args);
         System.exit(exitCode);
         return;
     }
     ```
   - `BatchHoroscopeCli.isCliInvocation(String[] args)` returns `true` iff `args != null && args.length > 0` and any element equals `"--batch"`, `"-h"`, or `"--help"`.

### 2.2 CLI Syntax & Flags (`app.astrosoft.export.BatchHoroscopeCli`)

```text
java -jar bin/AstroSoft.jar --batch [OPTIONS] <input_path...>
```

Both `--flag value` and `--flag=value` syntax are supported for options taking a value.

| Flag | Alias | Argument | Default | Description |
|---|---|---|---|---|
| `--batch` | *(none)* | *(flag)* | Required via `AstroSoft.jar` | Activates headless batch export mode. Accepted (no-op) if invoking `BatchHoroscopeCli.main` directly. |
| `--format` | `-F` | Comma-separated: `md`, `xml`, `pdf`, `all` (case-insensitive) | `md` | Output formats to generate. `all` expands to `md,xml,pdf`. Duplicates are deduplicated. Unknown tokens fail with exit code `2`. |
| `--out` | `-o` | Directory path | *(omitted)* | Root output directory. If omitted, outputs are written side-by-side in the same directory as each `.ash` file. Created via `mkdirs()` if absent; if it points to an existing regular file, fail with exit code `2`. |
| `--recursive` | `-r` | *(flag)* | `false` (top-level only) | Recurse into subdirectories when an input path is a directory. |
| `--overwrite` | `-f` | *(flag)* | `false` | Overwrite all existing outputs without prompting (`YES_TO_ALL`). Mutually exclusive with `--skip-existing`. |
| `--skip-existing` | `-s` | *(flag)* | `false` | Skip all charts with any existing target output file without prompting (`NO_TO_ALL`). Mutually exclusive with `--overwrite`. |
| `--ayanamsa` | *(none)* | `lahiri` \| `lahari` \| `raman` \| `kp` (case-insensitive) | `LAHARI` | Overrides Ayanamsa in-memory (`lahiri`/`lahari` -> `Ayanamsa.LAHARI`, `raman` -> `Ayanamsa.RAMAN`, `kp` -> `Ayanamsa.KRISHNAMURTHI`). |
| `--rahu-node` | *(none)* | `mean` \| `true` (case-insensitive) | `MEAN` | Overrides Rahu/Ketu Node mode in-memory (`RahuNode.MEAN` / `RahuNode.TRUE`). |
| `--log-level` | *(none)* | `off` \| `severe` \| `warning` \| `info` \| `fine` (case-insensitive) | `severe` | Controls runtime logging severity for `app.astrosoft` and `org.apache.fop` (silences noisy Apache FOP font/layout `WARNING`s by default during `--format pdf` / `all`). |
| `--help` | `-h` | *(flag)* | *(none)* | Prints usage help to `stdout` and exits with code `0`. |

**Validation Rules (Exit Code `2`):**
- Unknown flag, or value-taking flag at the end of `args` with no value.
- Both `--overwrite` and `--skip-existing` specified together.
- Zero positional `<input_path...>` arguments (unless `--help` is set).
- Any explicitly provided `<input_path>` does not exist.
- Any explicitly provided file `<input_path>` (not a directory) does not end with `.ash` (case-insensitive).
- `--out` points to an existing non-directory file.
- Duplicate target output paths detected across inputs under `--out` (e.g., passing `dirA/chart.ash` and `dirB/chart.ash` with `--out /out`, which both map to `/out/chart.md`).

### 2.3 Exit Codes
| Code | Meaning |
|---|---|
| `0` | Success (all discovered `.ash` files succeeded or were skipped; or 0 `.ash` files found in valid input directories; or `--help` printed). |
| `1` | Partial or total processing failure (one or more `.ash` files failed to load or export). |
| `2` | Invalid CLI arguments, missing/invalid input paths, output path collision, or fatal I/O setup error. |

---

## 3. Input Discovery, Output Paths & Conflict Resolution

### 3.1 Input File Discovery
- **Explicit file argument:** Must exist and end with `.ash` (case-insensitive); otherwise exit `2`.
- **Directory argument:**
  - Use `Files.walkFileTree` with a `SimpleFileVisitor<Path>` (with `maxDepth = recursive ? Integer.MAX_VALUE : 1`).
  - **Hidden directories:** In `preVisitDirectory`, skip subdirectories whose filename starts with `.` **only when** `!dir.equals(inputRoot)` (so an input root like `./charts` or `/Users/x/.data/charts` is never skipped).
  - **Unreadable subdirectories/files:** In `visitFileFailed`, log a warning (`log.warning(...)`) and return `FileVisitResult.CONTINUE` rather than aborting the walk.
  - **Symlinks:** Do not follow directory symlinks (`EnumSet.noneOf(FileVisitOption.class)`) to prevent cycles; regular `.ash` files (including symlinks to regular files) are accepted.
  - **Non-`.ash` files inside directories:** Silently ignored (logged at `FINE` level).
- **Deterministic Ordering & Deduplication:** Deduplicate discovered `.ash` files by `toRealPath()` (falling back to `toAbsolutePath().normalize()`) and sort lexicographically by path string.
- **Zero `.ash` files found:** Print `"No .ash files found."` to `stdout` and return exit code `0`.

### 3.2 Output Filename & Directory Layout
- **Filename Stem:** Strip trailing `.ash` (case-insensitive) from the `.ash` filename:
  - Example: `sample_chart_1.ash` -> `sample_chart_1.md`, `sample_chart_1.xml`, `sample_chart_1.pdf`.
- **Output Directory Rules:**
  - **When `--out` is NOT specified:** Output files are written into `ashFile.getParent()` (side-by-side with each `.ash` file, including inside subfolders when `--recursive` is enabled).
  - **When `--out <outDir>` IS specified:**
    - Top-level file or top-level directory scan (`--recursive == false`): `<outDir>/<stem>.<ext>`.
    - Recursive directory scan (`--recursive == true`): mirror the relative subdirectory path from the input root directory under `<outDir>`:
      - Example: Input root `/data/charts`, file `/data/charts/doctors/case_01.ash`, `--out /out` -> `/out/doctors/case_01.md`.
    - Before starting exports, check for any duplicate target base paths across all discovered inputs; if duplicates exist, report the colliding source files to `stderr` and exit with code `2`.
    - Create target parent directories (`Files.createDirectories(...)`) before writing.

### 3.3 Conflict Detection & Interactive Prompt (`y / n / [na] / ya`)
For each `.ash` chart, compute the list of target output files for all requested formats (e.g., `[foo.md, foo.xml]`).

1. **No target output file exists:** Proceed directly to generate all requested formats.
2. **Any target output file already exists** (whether all or a subset of requested formats exist):
   - Consult the active `OverwriteMode` state for the batch run:
     - `YES_TO_ALL` (set by `--overwrite` or prior `ya` answer): regenerate and overwrite all requested formats.
     - `NO_TO_ALL` (set by `--skip-existing`, prior `na`/empty-Enter answer, or non-interactive environment where `System.console() == null` or `Boolean.getBoolean("astrosoft.test.unattended")`): skip this chart and increment `skipped`.
     - `PROMPT` (default in an interactive terminal when neither `--overwrite` nor `--skip-existing` is passed):
       - Invoke `ConflictResolver.resolve(String stem, List<Path> existingFiles)`.
       - The default CLI resolver prints to `out` (flushed, no trailing newline):
         ```text
         Output already exists for <stem> (<comma-separated existing filenames>). Overwrite? [y/n/[na]/ya]: 
         ```
       - Reads one line (trimmed, lowercased) from `in`:
         - `""` (Enter) or `"na"` -> returns `ConflictDecision.NO_TO_ALL` (sets session policy to `NO_TO_ALL`, skips this chart and all subsequent conflicts).
         - `"n"` -> returns `ConflictDecision.NO` (keeps policy `PROMPT`, skips this chart only).
         - `"y"` -> returns `ConflictDecision.YES` (keeps policy `PROMPT`, regenerates & overwrites all requested formats for this chart only).
         - `"ya"` -> returns `ConflictDecision.YES_TO_ALL` (sets session policy to `YES_TO_ALL`, regenerates & overwrites this chart and all subsequent conflicts).
         - `null` (EOF on stdin) -> returns `ConflictDecision.NO_TO_ALL`.
         - Any other input -> prints `"Invalid choice. Enter y (yes), n (no), na (no to all, default), or ya (yes to all)."` and re-prompts.

---

## 4. Preference Isolation, Resource Safety & Synchronous Export

### 4.1 `AstrosoftPref` Temporary In-Memory Overrides & Listener Cleanup (`src/app/astrosoft/pref/AstrosoftPref.java`)
1. **Temporary in-memory overrides** (never written to `Preferences root`, never calling `flush()`):
   - Add private fields `overrideLanguage`, `overrideAyanamsa`, `overrideRahuNode`.
   - Add:
     - `public void setTemporaryOverrides(Language language, Ayanamsa ayanamsa, RahuNode rahuNode)`
     - `public void clearTemporaryOverrides()`
     - `public Language setTemporaryLanguage(Language language)` — sets `overrideLanguage` and returns the **previous** `overrideLanguage` value (which may be `null`), for scoped use by `AbstractExporter.export2Xml`.
   - Update getters `getLanguage()`, `getAyanamsa()`, `getRahuNode()` to return the corresponding non-null override before falling back to `root.get(...)`.
2. **Listener unregistration:**
   - Add `public void removePreferenceChangeListener(PreferenceChangeListener listener)` calling `root.removePreferenceChangeListener(listener)` (null-safe).
3. **Fix `AbstractExporter.export2Xml(Exportable)` (`src/app/astrosoft/export/AbstractExporter.java:76-88`):**
   - Replace `pref.setLanguage(Language.ENGLISH)` / `pref.setLanguage(currLang)` (which permanently mutates and flushes disk preferences!) with a scoped `try / finally`: `Language prev = pref.setTemporaryLanguage(Language.ENGLISH); try { ... } finally { pref.setTemporaryLanguage(prev); }`.
   - This guarantees **zero disk preference writes** during any XML/MD/PDF export (CLI or UI).

### 4.2 Resource Safety & Exception Propagation
1. **`AbstractExporter` (`src/app/astrosoft/export/AbstractExporter.java`):**
   - Store the underlying `Writer rawWriter` (`new BufferedWriter(new FileWriter(file))`) as a field.
   - Add a `protected void closeWriter()` helper that closes both `xmlWriter` and `rawWriter` safely inside a `finally` block (fixing the StAX file descriptor leak).
   - Do **not** swallow `IOException`/`XMLStreamException` in the constructor or `exportTableData(...)`; wrap and throw `RuntimeException`.
2. **`HoroscopeExporter` (`src/app/astrosoft/export/HoroscopeExporter.java`):**
   - Wrap `export(Horoscope)` in `try { ... } finally { closeWriter(); }` and rethrow exceptions as `RuntimeException` (instead of swallowing them).
   - Null-guard pre-1900 charts: `if (horoscope.getShadBala() != null) { horoscope.getShadBala().doExport(this); }`.
3. **`FOPTransformer` (`src/app/astrosoft/export/FOPTransformer.java`):**
   - Use try-with-resources for `OutputStream out = new BufferedOutputStream(new FileOutputStream(new File(pdfFile)))` (eliminating the `out.close()` NPE in `finally`).
   - Rethrow exceptions as `RuntimeException` and delete partial `pdfFile` on failure.
   - Downgrade `log.info("Template File + " + xslFile)` to `log.fine(...)`.
4. **`AstrosoftExporter` (`src/app/astrosoft/export/AstrosoftExporter.java`):**
   - Extract synchronous `public static void exportSync(final Type exporterType, final Exportable exportable, final String baseOutputFile, final boolean exportPdf, final boolean exportMd, final boolean exportXml)`.
   - Have `export(...)` delegate to `exportSync(...)` inside its `FutureTask` + `Thread`.
   - Remove `tempXml.deleteOnExit()` (rely strictly on `finally { if (tempXml != null && tempXml.exists()) tempXml.delete(); }`) to eliminate the JVM `DeleteOnExitHook` heap leak.
   - Downgrade per-file `log.info(...)` calls (lines 137, 146, 151) to `log.fine(...)`.
   - On failure in `exportSync`, delete any newly created 0-byte or partial output files for that chart before rethrowing.
   - *(Note legacy enum constant spelling: `AstrosoftExporter.Type.Horosocope`.)*
5. **`Horoscope.createFromFileReadOnly(String file)` (`src/app/astrosoft/core/Horoscope.java`):**
   - Wrap legacy fallback `FileInputStream` / `BufferedReader` in try-with-resources (fixing the stream leak on corrupted `.ash` files).
   - Provide `createFromFileReadOnly(String file)` (or a `boolean migrateLegacy` parameter) that does **not** call `h.saveToFile(file)` on legacy text `.ash` files and does not print stack traces to `System.out` (logs at `FINE`/`WARNING` instead).
   - `BatchHoroscopeExporter` calls `Horoscope.createFromFileReadOnly(ashPath)`, checks `if (h == null)` to record a failure, and unregisters `AstroSoft.getPreferences().removePreferenceChangeListener(h)` in `finally`.

---

## 5. Additive XML & Markdown Export Enrichments

All additions are **strictly additive** and maintain full compatibility with `horoscope2pdf.xsl`, `AstrosoftMarkdownExporterTest`, and `AstrosoftMultiFormatExportTest`.

### 5.1 128-Bit Privacy-Preserving Chart ID (`ChartId` / UUID)
To support privacy-preserving identification, zero-conflict multi-machine merging, and native PostgreSQL `UUID` storage without external JARs (while staying forward-compatible with a future `.ash` schema `ChartId` field):
- **Precedence Rule (unified in `ChartIdGenerator.resolve(BirthData birthData)` in `app.astrosoft.export`):**
  1. **Use existing `.ash` Chart ID if present:** When parsing `.ash` XML in `BirthData.valueOfXMLNode`, check for an optional `ChartId` attribute on `<BirthData>` first, then an optional `<ChartId>` child element (stored on `BirthData` as an optional `chartId` field via `getChartId()` without modifying `.ash` serialization in Phase 1). If `birthData.getChartId()` is non-null and non-blank, `ChartIdGenerator.resolve(birthData)` returns `birthData.getChartId().trim()` unchanged.
  2. **Fallback generation if absent:** Otherwise, `ChartIdGenerator.resolve(birthData)` computes a deterministic **128-bit RFC 4122 UUID (version 5 / SHA-256 derived)**:
     - Canonical input string: `String.format(Locale.US, "%s|%04d-%02d-%02d|%02d:%02d:%02d|%.6f|%.6f|%s|%s", name, year, month, date, hr, min, sec, lat, lon, tzId, sex)` (null-safe).
     - Hash with Java's standard `MessageDigest.getInstance("SHA-256")`.
     - Take the first 16 bytes (128 bits), set RFC 4122 version 5 (`byte[6] = (byte) ((byte[6] & 0x0F) | 0x50)`) and variant (`byte[8] = (byte) ((byte[8] & 0x3F) | 0x80)`), and format via `new java.util.UUID(msb, lsb).toString()` (canonical `8-4-4-4-12` lowercase UUID, 16 bytes natively in PostgreSQL `UUID`).
     - **Properties:** Zero external dependencies, non-reversible (cannot recover PII), globally collision-free across multi-machine merges, and 100% deterministic across re-exports of the same chart.
- **Emitted in Export Output as (both calling `ChartIdGenerator.resolve(horoscope.getBirthData())`):**
  - Attribute `ChartId="<id>"` on `<Horoscope ...>`
  - `<Information Name="Chart ID"><id></Information>` inside `<Horoscope-Information>` (which automatically renders in Markdown's `Horoscope Information` table).

### 5.2 New Constants in `src/app/astrosoft/consts/XmlConsts.java`
- Attributes: `ChartId = "ChartId"`, `StartIso = "startIso"`, `EndIso = "endIso"`.
- Tags:
  - Reuse existing `HOUSE_TAG` (`"House"`).
  - `HOUSE_FROM_MOON_TAG = new QName(XML_NS, "House-From-Moon")`
  - `VARGOTTAMA_TAG = new QName(XML_NS, "Vargottama")`
  - `HOUSE_ANALYSIS_TAG = new QName(XML_NS, "House-Analysis")`
  - `HOUSE_PAC_TAG = new QName(XML_NS, "House-PAC")`
  - `SIGN_TAG = new QName(XML_NS, "Sign")`
  - `LORD_TAG = new QName(XML_NS, "Lord")`
  - `LORD_HOUSE_TAG = new QName(XML_NS, "Lord-House")`
  - `LORD_SIGN_TAG = new QName(XML_NS, "Lord-Sign")`
  - `LORD_DIGNITY_TAG = new QName(XML_NS, "Lord-Dignity")`
  - `OCCUPANTS_TAG = new QName(XML_NS, "Occupants")`
  - `CLASSIFICATIONS_TAG = new QName(XML_NS, "Classifications")`
  - `CHART_NOTES_TAG = new QName(XML_NS, "Chart-Notes")`

### 5.3 Enrichments in `HoroscopeExporter.java`

#### A. Horoscope Information & Metadata (`exportHoroscopeInfo(Horoscope)`)
Dedicated `exportHoroscopeInfo(Horoscope horoscope)` method (`HoroscopeExporter.java:117`) opens `<Horoscope-Information>`, writes all existing rows from `horoscope.getInfoTableData()`, then appends the additive `<Information Name="...">` entries before closing `</Horoscope-Information>`:
- `Chart ID`: `ChartIdGenerator.resolve(horoscope.getBirthData())` (preserves `.ash` `ChartId` if present, else 128-bit RFC 4122 UUID fallback)
- `Birth DateTime ISO`: DST-aware ISO-8601 timestamp with numeric UTC offset (e.g., `1980-12-11T01:44:00+05:30`; checks `BirthData.getIsoDateTimeOverride()`)
- `Ayanamsa Name`: `AstroSoft.getPreferences().getAyanamsa().ayaName()` (normalizing `"Lahari"` to `"Lahiri"`)
- `Rahu Node`: `AstroSoft.getPreferences().getRahuNode().nodeName()`
- `Sex`: `birthData != null && birthData.sex() != null ? birthData.sex().toString() : "—"`
- `Latitude`: `place != null ? String.format(Locale.US, "%.6f", place.latitude()) : "—"`
- `Longitude`: `place != null ? String.format(Locale.US, "%.6f", place.longitude()) : "—"`
- `Country`: `place.country()` (when present)
- `TimeZone`: `place != null && place.astrosoftTimeZone() != null ? place.astrosoftTimeZone().id() : "—"`
- `Chart Type`: `"Natal"` (default)
- `Source File`: `BirthData.getSourceFile()` / `horoscope.getFilePath()` (when non-blank)
- `External URL`: when present
- `<Chart-Tags>/<Tag>` and `<Chart-Events>/<Event>`: emitted by `HoroscopeExporter.export(...)` when present (`XmlConsts.CHART_TAGS_TAG`, `TAG_TAG`, `CHART_EVENTS_TAG`, `EVENT_TAG`).

#### B. Per-Planet `House`, `House-From-Moon`, and `Vargottama`
Inside `exportPlanetaryInfoWithProperties(PlanetaryInfo planetaryInfo, Rasi ascRasi)`:
- `Rasi moonRasi = (planetRasi != null) ? planetRasi.get(Planet.Moon) : null;`
- `EnumMap<Planet, Integer> navChart = planetaryInfo.getDivChart(Varga.Navamsa);` *(Note: returns 1-based sign integers `1..12`; do NOT call buggy `getPlanetRasi(Varga)` without fixing it.)*
- For each `<Planet-Position>` row, after `<Aspects>`, emit:
  - `<House>`: `p == null || rasi == null || ascRasi == null ? "—" : String.valueOf(rasi.bhava(ascRasi))` *(Note: `Rasi.bhava(Rasi)` is ALREADY 1-based `1..12`! Do NOT add `+ 1`.)*
  - `<House-From-Moon>`: `p == null || rasi == null || moonRasi == null ? "—" : String.valueOf(rasi.bhava(moonRasi))` *(1-based `1..12`)*
  - `<Vargottama>`:
    - If `p == null || p.isAsc() || rasi == null || navChart == null || navChart.get(p) == null` -> `"—"`
    - Else `Rasi navRasi = Rasi.ofIndex(navChart.get(p) - 1);` -> `(rasi == navRasi) ? "Yes" : "No"`.
- **PDF Table Protection (`resources/export/planet-pos-template.xsl`):**
  - Update `planet-pos-template.xsl` to select the explicit 10 PDF columns (`Planet`, `Longitude`, `Rasi`, `NakshathraPada`, `JaiminiKaraka`, `Retrograde`, `Combust`, `Dignity`, `Functional-Status`, `Aspects`) in **both** `<fo:table-header>` AND `<fo:table-body>` (replacing `<xsl:call-template name="table-row" />` on line 32 with an inline `<fo:table-row height="15pt">` iterating the same 10 elements, leaving shared `resources/export/table-row-template.xsl` untouched for other templates). This prevents `500pt` PDF table overflow while XML and Markdown carry all 13 columns.
  - Update `AstrosoftMultiFormatExportTest.verifyPlanetaryPositionsMatch(...)` to assert that the 10 PDF columns match the corresponding 10 Markdown columns (while verifying the 3 extra columns exist in XML & MD).

#### C. House Analysis / PAC (`<House-Analysis>`)
Immediately after `exportChartProperties(horoscope.getAscendant())`, call `exportHouseAnalysis(horoscope)` using `HousePACCalculator.calculateAll(horoscope)`:
```xml
<House-Analysis>
  <House-PAC No="1">
    <Sign>Kanya</Sign>
    <Lord>Mercury</Lord>
    <Lord-House>3</Lord-House>
    <Lord-Sign>Vrichika</Lord-Sign>
    <Lord-Dignity>Neutral</Lord-Dignity>
    <Occupants>Jupiter, Saturn</Occupants>
    <Aspects>None</Aspects>
    <Classifications>Kendra, Trikona</Classifications>
  </House-PAC>
  ... (Houses 1 to 12)
</House-Analysis>
```
Exact formatting rules:
- `<Sign>` and `<Lord-Sign>`: `rasi.toString()` (matches `<Rasi>` convention, e.g., `Kanya`, `Vrichika`).
- `<Lord>`: `pac.getLord().toString()`.
- `<Lord-House>`: `String.valueOf(lp.getHouse())` (`1..12`).
- `<Lord-Dignity>`: reuse `formatDignity(lp.getLord(), lp.getRasi())` for consistency with `<Planet-Position>/<Dignity>` (includes `Moolatrikona`).
- `<Occupants>`: comma-separated `occ.getPlanet().toString()`, or `"None"` if empty.
- `<Aspects>`: comma-separated `asp.getPlanet().toString()`, or `"None"` if empty.
- `<Classifications>`: comma-separated `pac.getClassifications()`, or `"None"` if empty.

#### D. Chart Notes (`<Chart-Notes>`)
Immediately after `exportHouseAnalysis(horoscope)`:
- If `horoscope.getNotes() != null && !horoscope.getNotes().trim().isEmpty()`:
  - Strip XML 1.0 illegal control characters (`[\x00-\x08\x0B\x0C\x0E-\x1F]`).
  - Write `<Chart-Notes>` using `xmlef.createCharacters(sanitizedNotes)` (NOT CDATA, avoiding `]]>` hazards).

#### E. Locale-Safe ISO-8601 Date Attributes on `<Major-Dasa>` & `<Sub-Dasa>`
- Add an overload in `AbstractExporter`:
  `protected void exportTableData(TableData<? extends TableRowData> data, ColumnMetaData colMetaData, QName tableTag, List<Attribute> tableAttrs, QName rowTag)`
  - Update the 4-arg `exportTableData` (`AbstractExporter.java:126`) to pass `Collections.emptyList()` (avoiding compile-time `null` overload ambiguity between `Attribute` and `List<Attribute>`), and have the single-`Attribute` overload delegate using `titleAttribute != null ? Collections.singletonList(titleAttribute) : Collections.emptyList()`.
- Format `startIso` and `endIso` directly from `AstroUtil.decimalYearToDate(d.getStart())` / `d.getEnd()` using `SimpleDateFormat("yyyy-MM-dd", Locale.US)` (avoiding locale-dependent string parsing of `dd-MMM-yyyy`).
- Emit `startIso="YYYY-MM-DD"` and `endIso="YYYY-MM-DD"` on every `<Major-Dasa>` and `<Sub-Dasa>` alongside the existing `Dasa` and `Period` attributes.

### 5.4 Rendering Enrichments in `AstrosoftMarkdownExporter.java`
Preserve backward compatibility with legacy XML files (such as `tests/charts/sample_chart_1_horoscope.xml`) and satisfy `AstrosoftMarkdownExporterTest`:
1. **Horoscope Information (`## 1. Horoscope Information`):** Automatically renders the new `<Information>` rows (`Chart ID`, `Ayanamsa Name`, `Rahu Node`, `Sex`, `Latitude`, `Longitude`, `TimeZone`).
2. **Planetary Positions (`## 2. Planetary Positions`):**
   - If `<House>` is present on the first `<Planet-Position>`, append `House | House From Moon | Vargottama` after `Aspects` (exact header name `House From Moon` for consistency with `Functional Status`).
   - Otherwise preserve existing 10-column (or legacy 5-column) layout.
3. **Chart Properties (`## 3. Chart Properties`):** Unchanged (stays Section `## 3` so `AstrosoftMarkdownExporterTest` remains green).
4. **House Analysis (PAC) (`## 4. House Analysis (PAC)` — placed immediately after Chart Properties):**
   - Rendered only if `<House-Analysis>` is present.
   - Columns: `| House | Sign | Lord | Lord Placed | Lord Dignity | Occupants | Aspects | Classifications |`
   - `Lord Placed` cell format: `<Lord-House> (<Lord-Sign>)` (e.g., `3 (Vrichika)` — contains both XML leaf values verbatim so `verifyXmlEquivalence` passes).
5. **Chart Notes (placed immediately after House Analysis, before Varga Charts):**
   - Rendered only if `<Chart-Notes>` is present and non-empty: `## N. Chart Notes` followed by the note text.
6. **Varga Charts (`## N. Varga Charts`) — `House (Whole Sign)` Row:**
   - Keep the 12 sign columns in canonical zodiac order (`1 (Mesha)` through `12 (Meena)`).
   - For each Varga `<Chart>`, insert a dedicated row labeled **`House (Whole Sign)`** immediately after the `Sign` header row and before the `Planets` row:
     - Locate the sign number `ascSign` (`1..12`) in that Varga chart whose `<House No="ascSign">` contains the Ascendant (`Asc` / `As` / `Ascendant`).
     - Compute the Whole Sign house number for each sign `s` (`1..12`) as `((s - ascSign + 12) % 12) + 1` (so the sign containing `Asc` is `1`, the next zodiac sign is `2`, wrapping around from `12 (Meena)` to `1 (Mesha)`, ending with the sign prior to `Asc` as `12`).
     - Example (`Asc` in `4 (Kataka)`): `4 (Kataka) -> 1`, `5 (Simha) -> 2`, `6 (Kanya) -> 3`, ..., `12 (Meena) -> 9`, `1 (Mesha) -> 10`, `2 (Vrishabha) -> 11`, `3 (Mithuna) -> 12`.
     - If a chart has no Ascendant token in any sign, render `"-"` for all cells in the `House (Whole Sign)` row.
   - Ashtavarga tables remain unchanged (2 rows: `Sign` and `Value`).

---

## 6. Concrete API Signatures (`package app.astrosoft.export`)

### 6.1 Data Records & Interfaces
```java
public enum OverwriteMode { PROMPT, YES_TO_ALL, NO_TO_ALL }
public enum ConflictDecision { YES, NO, NO_TO_ALL, YES_TO_ALL }

@FunctionalInterface
public interface ConflictResolver {
    ConflictDecision resolve(String chartStem, List<Path> existingFiles);
}

public record BatchExportConfig(
    List<Path> inputs,
    Path outputDir,             // nullable (null = side-by-side)
    boolean recursive,
    boolean exportMd,
    boolean exportXml,
    boolean exportPdf,
    OverwriteMode initialOverwriteMode,
    Ayanamsa ayanamsa,
    RahuNode rahuNode
) {}

public record FailureRecord(Path sourceFile, String errorMessage) {}

public record BatchExportSummary(
    int totalDiscovered,
    int succeeded,
    int skipped,
    int failed,
    List<FailureRecord> failures,
    long elapsedMs
) {}
```

### 6.2 Service & CLI Entry Points
- **`BatchHoroscopeExporter`:**
  - `public BatchExportSummary export(BatchExportConfig config, ConflictResolver resolver, PrintStream out, PrintStream err)`
- **`BatchHoroscopeCli`:**
  - `public static boolean isCliInvocation(String[] args)`
  - `public static int run(String[] args)` (delegates to `run(args, new BufferedReader(new InputStreamReader(System.in)), System.out, System.err, System.console() != null && !Boolean.getBoolean("astrosoft.test.unattended"))`)
  - `public static int run(String[] args, BufferedReader in, PrintStream out, PrintStream err, boolean interactive)` (testable entry point)
  - `public static void main(String[] args)` (calls `System.exit(run(args))`)

### 6.3 Console Output & Logging Hygiene
- Internal tracing uses `log.fine(...)`; failures use `log.warning(...)` / `log.severe(...)` (never per-file `log.info(...)`).
- `BatchHoroscopeCli` applies `--log-level` (default `Level.SEVERE`) to `Logger.getLogger("org.apache.fop")` and `Logger.getLogger("app.astrosoft")` (plus root `ConsoleHandler` when `fine` is requested) so Apache FOP layout warnings do not clutter batch CLI output unless explicitly requested via `--log-level warning` or `--log-level fine`.
- CLI progress lines written to `out`:
  - `[1/12] Exported: sample_chart_1.ash -> sample_chart_1.md`
  - `[2/12] Skipped (exists): sample_chart_2.ash`
- Per-file failures written to `err`:
  - `[3/12] FAILED: broken.ash (<reason>)`
- Final summary written to `out` (plus multi-line `Per-Category / Per-Year Breakdown` and `export_summary.txt` in `config.outputDir()` when `--out` is set):
  - `Batch export complete in 1.42s — Total: 12, Succeeded: 10, Skipped: 1, Failed: 1`

---

## 7. Verification & Test Plan

All tests live in `src/app/astrosoft/core/test/`, use anonymized fixtures from `tests/charts/` and temporary directories under `java.io.tmpdir` (cleaned in `tearDown()`), and run headlessly via `ant test -Dtestcase=<class>`:

1. **`BatchHoroscopeExporterTest` (`extends TestCase` — JUnit 3, matching `AstrosoftMarkdownExporterTest`):**
   - **CLI Parsing:** Defaults (`md`, top-level, `LAHARI`, `MEAN`), `--format all`, `--format md,xml,pdf`, `--format=xml`, `--ayanamsa lahiri|lahari|raman|kp`, `--rahu-node mean|true`, unknown flag -> `2`, missing flag value -> `2`, `--overwrite` + `--skip-existing` -> `2`, explicit non-`.ash` file -> `2`, missing input path -> `2`, `--help` -> `0`.
   - **Discovery & Output Paths:** Top-level ignores subdirs and non-`.ash` files; `--recursive` finds nested `.ash` files and ignores `.hidden` subdirs below root; side-by-side output; `--out` mirroring relative subfolders; duplicate output collision under `--out` -> exit `2`; empty directory -> exit `0`.
   - **Conflict Resolution (`y / n / [na] / ya`):**
     - `y` overwrites current only and re-prompts on next.
     - `n` skips current only and re-prompts on next.
     - `""` (Enter) and `na` skip current and all subsequent conflicts without re-prompting.
     - `ya` overwrites current and all subsequent conflicts without re-prompting.
     - Invalid input re-prompts until valid; EOF defaults to `na`.
     - Partial overlap (`.md` exists, `.xml` missing) triggers conflict resolution (honors `--skip-existing` / `na` without clobbering `.md`).
     - Non-interactive mode defaults to `na` (never blocks).
   - **Preference Isolation:** Set persisted preferences to `TAMIL` + `RAMAN` + `TRUE`; run batch with defaults (`ENGLISH` + `LAHARI` + `MEAN`); assert exported XML has `Lahari` and `Mean Node`, and assert `AstroSoft.getPreferences()` persisted values remain `TAMIL` + `RAMAN` + `TRUE`.
   - **128-bit Chart ID:** Verify `ChartId` attribute on `<Horoscope>` and `Chart ID` in `<Horoscope-Information>` / Markdown: (a) when `.ash` has no `ChartId`, emits a deterministic 128-bit RFC 4122 UUID (`8-4-4-4-12` lowercase) that is identical across re-exports and distinct across different charts; (b) when `.ash` already contains a `ChartId`, preserves and emits that exact ID unchanged.
   - **Additive XML & MD Enrichments:** Verify `<House>` (`1..12` — specifically asserting Ascendant is `1` and no planet is `13`!), `<House-From-Moon>` (`1..12`), `<Vargottama>`, `<House-Analysis>` (12 `<House-PAC>` nodes), `Ayanamsa Name`, `Rahu Node`, `Latitude`, `Longitude`, `TimeZone`, `startIso`/`endIso` on `<Major-Dasa>`/`<Sub-Dasa>`, `<Chart-Notes>`, Varga chart `| House (Whole Sign) |` row wrap-around math (including `Asc` = `1` and sign before `Asc` = `12`), `--log-level` flag validation (`off|severe|warning|info|fine` + invalid value -> exit `2`), and Markdown rendering + `verifyXmlEquivalence`.
   - **Error Isolation & Exit Code:** Mix valid `.ash` files with a corrupted `.ash` file; verify valid files succeed, corrupted file is reported in `failures` with no partial output left behind, and CLI exits with code `1`.
   - **Read-Only Guarantee:** Verify source `.ash` files are unmodified (same checksum/timestamp) after batch export.
2. **Existing Regression Suites (must all pass):**
   - `ant test -Dtestcase=app.astrosoft.core.test.BatchHoroscopeExporterTest`
   - `ant test -Dtestcase=app.astrosoft.core.test.AstrosoftMarkdownExporterTest`
   - `ant test -Dtestcase=app.astrosoft.core.test.AstrosoftMultiFormatExportTest`
   - `ant test` (runs default `LegacyScreensRegressionTest`)
