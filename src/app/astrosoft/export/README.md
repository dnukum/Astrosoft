# Astrosoft Exporters (`app.astrosoft.export`)

## Overview
XML, Markdown, and PDF (Apache FOP) export pipelines, privacy-preserving Chart ID generation, headless batch horoscope CLI (`BatchHoroscopeCli`), and external corpus importers (`AdbBatchExporter`, `AstroSeekBatchExporter`).

## Interface
- **Visitor & Base Exporters:** `Exportable` (`[Exportable.java:doExport]`), `Exporter` (`[Exporter.java:export2Xml]`), `AbstractExporter` (`[AbstractExporter.java:export2Xml]`, `[AbstractExporter.java:exportTableData]`), `HoroscopeExporter` (`[HoroscopeExporter.java:export]`), `CompatibilityExporter`, `PanchangExporter`, `XMLHelper` (`[XMLHelper.java:parseXML]`, `[XMLHelper.java:saveXML]`), `StaxProcessor`.
- **Multi-Format Orchestration:** `AstrosoftExporter` (`[AstrosoftExporter.java:exportSync]`, `[AstrosoftExporter.java:export2Pdf]`, `[AstrosoftExporter.java:export2Markdown]`), `FOPTransformer` (`[FOPTransformer.java:exportToPDF]`), `AstrosoftMarkdownExporter` (`[AstrosoftMarkdownExporter.java:exportToMarkdown]`).
- **Batch CLI & IDs:** `BatchHoroscopeCli` (`[BatchHoroscopeCli.java:isCliInvocation]`, `[BatchHoroscopeCli.java:run]`), `BatchHoroscopeExporter` (`[BatchHoroscopeExporter.java:export]`, `[BatchHoroscopeExporter.java:isAshFile]`), `ChartIdGenerator` (`[ChartIdGenerator.java:resolve]`).
- **Corpus & Transit Tools:** `AdbBatchExporter` (`[AdbBatchExporter.java:runExport]`), `AstroSeekBatchExporter` (`[AstroSeekBatchExporter.java:runExport]`), `TransitTableGenerator` (`[TransitTableGenerator.java:computeTransits]`, `[TransitTableGenerator.java:writeCsv]`).

## Invariants
- **Preference Isolation:** `AbstractExporter.export2Xml` and `BatchHoroscopeExporter.export` apply in-memory `Language.ENGLISH` / calculation overrides and restore/unregister listeners in `finally` (`[AbstractExporter.java:export2Xml]`, `[BatchHoroscopeExporter.java:export]`).
- **DOM Feature Detection:** `AstrosoftMarkdownExporter` feature-detects `<Navamsa-Sign>`, `<SAV>`, and `<Chandra-House-Analysis>` (`<Chandra-House>`) in the XML DOM so legacy XML files render without blank columns or broken tables (`[AstrosoftMarkdownExporter.java:exportHoroscope]`).
- **Resource & XML Safety:** Exporters close writers in `finally` and strip illegal XML 1.0 control chars from notes (`[HoroscopeExporter.java:export]`); `AdbBatchExporter` and `AstroSeekBatchExporter` disable DTD/external entities on `XMLInputFactory` and filter to Rodden Rating `AA`.
- **Batch Collision & Exit Codes:** `BatchHoroscopeExporter.discoverJobs` throws `OutputCollisionException` on duplicate normalized output paths (`[BatchHoroscopeExporter.java:discoverJobs]`); `BatchHoroscopeCli` returns `0` (`EXIT_OK`), `1` (`EXIT_PARTIAL_FAILURE`), or `2` (`EXIT_INVALID_ARGS`).
- **Contiguous Transits:** `TransitTableGenerator.validateRows` rejects gaps, overlaps, or inverted dates with `IllegalStateException` (`[TransitTableGenerator.java:validateRows]`).

## Side Effects
- **Disk I/O:** Reads `.ash`/`.xml`/`.xlsx` inputs, writes `.xml`/`.md`/`.pdf`/`export_summary.txt`/CSV files, creates `.bak` backups in `XMLHelper.saveXML`, and deletes partial output files on export failure.
- **Process / Logging / Prefs:** `BatchHoroscopeCli.main` and `TransitTableGenerator.main` call `System.exit(...)`; `BatchHoroscopeCli` adjusts `java.util.logging.Logger` levels; `AstrosoftExporter.export` spawns a `Thread` for `FutureTask`.

## Verification
- Run: `ant test -Dtestcase=app.astrosoft.core.test.BatchHoroscopeExporterTest`
