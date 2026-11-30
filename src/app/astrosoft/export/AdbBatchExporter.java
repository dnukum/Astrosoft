package app.astrosoft.export;

import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;

import app.astrosoft.beans.BirthData;
import app.astrosoft.beans.ChartEvent;
import app.astrosoft.beans.Place;
import app.astrosoft.consts.AstroConsts;
import app.astrosoft.consts.Ayanamsa;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.RahuNode;
import app.astrosoft.consts.Sex;
import app.astrosoft.core.Horoscope;
import app.astrosoft.pref.AstrosoftPref;
import app.astrosoft.ui.AstroSoft;
import swisseph.SweDate;

/**
 * High-performance batch exporter for AstroDatabank (ADB) records to Phase 1+ Jyotish-DB XML format.
 * Features strict Rodden Rating "AA" filtering, deterministic UUIDv5 ChartId, exact historical LMT/TZ offsets,
 * 21 Vargas, Ashtakavarga, Shadbala, Vimshottari Dasas, hierarchical research tags, and dated life events.
 */
public class AdbBatchExporter {

    private static final Logger log = Logger.getLogger(AdbBatchExporter.class.getName());

    public static final UUID NAMESPACE_DNS = UUID.fromString("6ba7b810-9dad-11d1-80b4-00c04fd430c8");

    private static final Pattern LAT_PATTERN = Pattern.compile("^(\\d+)([nsNS])(\\d*)$");
    private static final Pattern LON_PATTERN = Pattern.compile("^(\\d+)([ewEW])(\\d*)$");

    public record AdbExportConfig(
            Path inputFile,
            Path outputDir,
            boolean skipExisting,
            int minYear,
            int maxYear,
            int shardSize,
            int limit
    ) {}

    public record FailureRecord(String adbId, String name, String reason) {}

    public record ExportSummary(
            int totalScanned,
            int filteredNonAa,
            int filteredPre1800,
            int filteredMissingData,
            int totalFiltered,
            int eligibleCount,
            int succeeded,
            int skipped,
            int failed,
            Map<String, Integer> shardingCounts,
            List<FailureRecord> failures,
            long elapsedMs
    ) {}

    public static UUID generateUuidV5(UUID namespace, String name) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            ByteBuffer bb = ByteBuffer.wrap(new byte[16]);
            bb.putLong(namespace.getMostSignificantBits());
            bb.putLong(namespace.getLeastSignificantBits());
            md.update(bb.array());
            md.update(name.getBytes(StandardCharsets.UTF_8));
            byte[] bytes = md.digest();
            bytes[6] = (byte) ((bytes[6] & 0x0f) | 0x50); // Version 5
            bytes[8] = (byte) ((bytes[8] & 0x3f) | 0x80); // RFC 4122 variant
            ByteBuffer res = ByteBuffer.wrap(bytes);
            return new UUID(res.getLong(), res.getLong());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 unavailable for UUIDv5", e);
        }
    }

    private static double parseCoordValue(int deg, String rest) {
        if (rest == null || rest.isEmpty()) {
            return deg;
        }
        if (rest.length() <= 2) {
            int min = Integer.parseInt(rest);
            return deg + (min / 60.0);
        }
        int min = Integer.parseInt(rest.substring(0, 2));
        double sec = Double.parseDouble(rest.substring(2));
        return deg + (min / 60.0) + (sec / 3600.0);
    }

    public static Double parseLatitude(String raw) {
        if (raw == null) return null;
        Matcher m = LAT_PATTERN.matcher(raw.trim());
        if (!m.matches()) return null;
        int deg = Integer.parseInt(m.group(1));
        String minStr = m.group(3);
        double val = parseCoordValue(deg, minStr);
        char dir = Character.toLowerCase(m.group(2).charAt(0));
        double result = (dir == 's') ? -val : val;
        if (result < -90.0 || result > 90.0) return null;
        return result;
    }

    public static Double parseLongitude(String raw) {
        if (raw == null) return null;
        Matcher m = LON_PATTERN.matcher(raw.trim());
        if (!m.matches()) return null;
        int deg = Integer.parseInt(m.group(1));
        String minStr = m.group(3);
        double val = parseCoordValue(deg, minStr);
        char dir = Character.toLowerCase(m.group(2).charAt(0));
        double result = (dir == 'w') ? -val : val;
        if (result < -180.0 || result > 180.0) return null;
        return result;
    }

    public static String normalizeTag(String raw) {
        if (raw == null) return null;
        String[] parts = raw.split(":");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            String cleaned = p.replaceAll("[^a-zA-Z0-9 _\\-]", "").trim().replaceAll("\\s+", " ");
            if (!cleaned.isEmpty()) {
                if (sb.length() > 0) sb.append("/");
                sb.append(cleaned);
            }
        }
        String res = sb.toString();
        while (res.startsWith("/")) res = res.substring(1);
        while (res.endsWith("/")) res = res.substring(0, res.length() - 1);
        if (res.length() > 120) {
            res = res.substring(0, 120).replaceAll("/+$", "");
        }
        return res.isEmpty() ? null : res;
    }

    public static String mapEventType(String sevcode) {
        if (sevcode == null) return "Event";
        String lower = sevcode.toLowerCase(Locale.ROOT);
        if (lower.contains("marriage")) return "Marriage";
        if (lower.contains("divorce")) return "Divorce";
        if (lower.contains("death")) return "Death";
        if (lower.contains("prize") || lower.contains("award")) return "Awards";
        if (lower.contains("accident")) return "Accident";
        if (lower.contains("childbirth") || lower.contains("birth of")) return "Childbirth";
        if (lower.contains("job") || lower.contains("career") || lower.contains("work")) return "Career";
        if (lower.contains("crime") || lower.contains("arrest") || lower.contains("prison")) return "Legal";
        if (lower.contains("health") || lower.contains("depress") || lower.contains("disease")) return "Health";
        if (lower.contains("degree") || lower.contains("graduat") || lower.contains("study")) return "Education";

        String firstPart = sevcode.split(":")[0].replaceAll("[^a-zA-Z0-9 _\\-]", "").trim();
        return firstPart.isEmpty() ? "Event" : firstPart;
    }

    public static Integer parseIntSafe(String s) {
        if (s == null) return null;
        String trimmed = s.trim();
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException e) {
            Matcher m = Pattern.compile("(\\d+)").matcher(trimmed);
            if (m.find()) {
                try {
                    return Integer.parseInt(m.group(1));
                } catch (Exception ignored) {}
            }
            return null;
        }
    }

    public static Double parseDoubleSafe(String s) {
        if (s == null) return null;
        String trimmed = s.trim();
        try {
            return Double.parseDouble(trimmed);
        } catch (NumberFormatException e) {
            Matcher m = Pattern.compile("([-+]?\\d+(?:\\.\\d+)?)").matcher(trimmed);
            if (m.find()) {
                try {
                    return Double.parseDouble(m.group(1));
                } catch (Exception ignored) {}
            }
            return null;
        }
    }

    private static int[] parseTimeSafe(String text) {
        if (text == null) return null;
        Matcher m = Pattern.compile("(\\d{1,2}):(\\d{2})(?::(\\d{2}))?").matcher(text);
        if (m.find()) {
            int hr = Integer.parseInt(m.group(1));
            int min = Integer.parseInt(m.group(2));
            int sec = m.group(3) != null ? Integer.parseInt(m.group(3)) : 0;
            return new int[]{hr, min, sec};
        }
        return null;
    }

    public static String sanitizeFilename(String name) {
        if (name == null || name.trim().isEmpty()) return "Chart";
        String clean = name.trim().replaceAll("[^a-zA-Z0-9_\\-]", "_").replaceAll("_+", "_");
        clean = clean.replaceAll("^_+", "").replaceAll("_+$", "");
        if (clean.length() > 60) {
            clean = clean.substring(0, 60).replaceAll("_+$", "");
        }
        return clean.isEmpty() ? "Chart" : clean;
    }

    public ExportSummary runExport(AdbExportConfig config, PrintStream out) {
        long startNanos = System.nanoTime();
        if (out != null) {
            out.println("Starting AstroDatabank AA Batch Export...");
            out.println("Input: " + config.inputFile());
            out.println("Output: " + config.outputDir());
            out.println("Skip Existing: " + config.skipExisting());
            out.println("Year Range: " + config.minYear() + " - " + config.maxYear());
        }

        try {
            Files.createDirectories(config.outputDir());
        } catch (IOException e) {
            throw new RuntimeException("Could not create output directory: " + config.outputDir(), e);
        }

        int totalScanned = 0;
        int filteredNonAa = 0;
        int filteredPre1800 = 0;
        int filteredMissingData = 0;
        int succeeded = 0;
        int skipped = 0;
        int failed = 0;
        Map<String, Integer> shardingCounts = new LinkedHashMap<>();
        List<FailureRecord> failures = new ArrayList<>();

        // Ensure calculation defaults
        AstrosoftPref pref = AstroSoft.getPreferences();
        pref.setTemporaryOverrides(Language.ENGLISH, Ayanamsa.LAHARI, RahuNode.MEAN);

        XMLInputFactory factory = XMLInputFactory.newInstance();
        // Disallow external entities for security
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);

        int exportedEligibleIndex = 0;

        try (InputStream in = new FileInputStream(config.inputFile().toFile())) {
            XMLStreamReader reader = factory.createXMLStreamReader(in, "UTF-8");

            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.START_ELEMENT && "adb_entry".equals(reader.getLocalName())) {
                    totalScanned++;
                    String adbId = reader.getAttributeValue(null, "adb_id");

                    EntryData entry = parseEntry(reader, adbId);

                    // 1. Filter: Rodden Rating == AA
                    if (!"AA".equalsIgnoreCase(entry.roddenRating) && !"1".equals(entry.rrc)) {
                        filteredNonAa++;
                        continue;
                    }

                    // 2. Filter: Valid coordinates, birth date, birth time, timezone
                    if (entry.year == null || entry.month == null || entry.day == null ||
                        entry.hour == null || entry.minute == null ||
                        entry.latitude == null || entry.longitude == null ||
                        entry.jdUt == null) {
                        filteredMissingData++;
                        log.warning("ADB " + adbId + " skipped: missing essential birth/coordinate data");
                        continue;
                    }

                    // 3. Filter: Year >= minYear (default 1800) and <= maxYear (default 2200)
                    if (entry.year < config.minYear() || entry.year > config.maxYear()) {
                        filteredPre1800++;
                        continue;
                    }

                    if (config.limit() > 0 && succeeded >= config.limit()) {
                        break;
                    }

                    // Eligible record
                    int currentFileIndex = exportedEligibleIndex++;
                    int shardNum = currentFileIndex / config.shardSize();
                    String shardFolder = String.format(Locale.ROOT, "%02d", shardNum);
                    Path shardPath = config.outputDir().resolve(shardFolder);

                    String cleanName = sanitizeFilename(entry.displayName);
                    String fileName = "ADB_" + adbId + "_" + cleanName + ".xml";
                    Path targetFile = shardPath.resolve(fileName);

                    if (config.skipExisting() && Files.exists(targetFile) && targetFile.toFile().length() > 0) {
                        skipped++;
                        shardingCounts.put(shardFolder, shardingCounts.getOrDefault(shardFolder, 0) + 1);
                        continue;
                    }

                    // Process single record with error isolation
                    try {
                        Files.createDirectories(shardPath);
                        exportSingleChart(entry, targetFile);
                        succeeded++;
                        shardingCounts.put(shardFolder, shardingCounts.getOrDefault(shardFolder, 0) + 1);
                        if (out != null && succeeded % 500 == 0) {
                            out.println("Exported " + succeeded + " charts... (current: " + fileName + ")");
                        }
                    } catch (Exception ex) {
                        failed++;
                        failures.add(new FailureRecord(adbId, entry.displayName, ex.getMessage()));
                        log.log(Level.SEVERE, "Failed exporting ADB " + adbId + " (" + entry.displayName + "): " + ex.getMessage(), ex);
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Fatal error parsing ADB XML file: " + e.getMessage(), e);
        }

        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;
        int totalFiltered = filteredNonAa + filteredPre1800 + filteredMissingData;
        int eligibleCount = totalScanned - totalFiltered;

        ExportSummary summary = new ExportSummary(
                totalScanned,
                filteredNonAa,
                filteredPre1800,
                filteredMissingData,
                totalFiltered,
                eligibleCount,
                succeeded,
                skipped,
                failed,
                shardingCounts,
                failures,
                elapsedMs
        );

        writeSummaryReport(config, summary);

        if (out != null) {
            out.println("\nBatch Export Completed in " + (elapsedMs / 1000.0) + "s");
            out.println("Total ADB records scanned: " + totalScanned);
            out.println("Filtered Non-AA:           " + filteredNonAa);
            out.println("Filtered Pre-1800:         " + filteredPre1800);
            out.println("Filtered Missing Data:     " + filteredMissingData);
            out.println("Total Eligible AA:         " + eligibleCount);
            out.println("Successfully Exported:     " + succeeded);
            out.println("Skipped (--skip-existing): " + skipped);
            out.println("Failed:                    " + failed);
            out.println("Summary written to: " + config.outputDir().resolve("export_summary.txt"));
        }

        return summary;
    }

    /**
     * Source-independent chart specification shared by the batch exporters
     * (AstroDatabank, VedAstro/Astro-Seek). {@code offsetMillis} is the exact historical
     * UTC offset (standard, daylight, or LMT) of the local civil birth time.
     */
    public record ChartSpec(
            String chartId,
            String displayName,
            Sex sex,
            int year, int month, int day,
            int hour, int minute, int second,
            int offsetMillis,
            String placeName,
            String countryName,
            double latitude,
            double longitude,
            String chartType,
            String externalUrl,
            String sourceFile,
            List<String> tags,
            List<ChartEvent> events,
            String notes
    ) {}

    /** Formats a local civil time with its UTC offset as ISO-8601, e.g. {@code 1879-03-14T11:30:00+00:40}. */
    public static String formatIsoDateTime(int year, int month, int day, int hour, int minute, int second, int offsetMillis) {
        int totalMinutes = (int) Math.round(offsetMillis / 60_000.0);
        String sign = (totalMinutes >= 0) ? "+" : "-";
        int absMinutes = Math.abs(totalMinutes);
        return String.format(Locale.US, "%04d-%02d-%02dT%02d:%02d:%02d%s%02d:%02d",
                year, month, day, hour, minute, second, sign, absMinutes / 60, absMinutes % 60);
    }

    /** Computes all Phase 1 sections for the given spec and writes the Jyotish-DB XML to {@code targetFile}. */
    public static void writeChart(ChartSpec spec, Path targetFile) {
        double offsetHours = spec.offsetMillis() / (double) AstroConsts.MILLIS_IN_HR;
        Place place = new Place(spec.placeName(), null, spec.countryName(), spec.latitude(), spec.longitude(), offsetHours);
        place.setTimeZone(offsetHours);

        BirthData bd = new BirthData(spec.displayName(), spec.sex(), spec.day(), spec.month(), spec.year(),
                spec.hour(), spec.minute(), spec.second(), place);
        bd.setChartId(spec.chartId());
        bd.setIsoDateTimeOverride(formatIsoDateTime(spec.year(), spec.month(), spec.day(),
                spec.hour(), spec.minute(), spec.second(), spec.offsetMillis()));
        bd.setChartType(spec.chartType());
        bd.setExternalUrl(spec.externalUrl());
        bd.setSourceFile(spec.sourceFile());
        bd.setChartTags(spec.tags());
        bd.setChartEvents(spec.events());

        Horoscope horoscope = new Horoscope(bd);
        if (spec.notes() != null && !spec.notes().trim().isEmpty()) {
            horoscope.setNotes(spec.notes().trim());
        }

        new HoroscopeExporter(targetFile.toAbsolutePath().toString()).export(horoscope);
    }

    private static void exportSingleChart(EntryData entry, Path targetFile) {
        // Compute exact historical offset from jd_local - jd_ut
        double timeDecimal = entry.hour + (entry.minute / 60.0) + (entry.second / 3600.0);
        double jdLocal = new SweDate(entry.year, entry.month, entry.day, timeDecimal).getJulDay();
        int offsetMillis = (int) Math.round((jdLocal - entry.jdUt) * 86_400_000.0);

        writeChart(new ChartSpec(
                generateUuidV5(NAMESPACE_DNS, "adb:" + entry.adbId).toString(),
                entry.displayName, entry.sex,
                entry.year, entry.month, entry.day, entry.hour, entry.minute, entry.second,
                offsetMillis, entry.placeName, entry.countryName, entry.latitude, entry.longitude,
                entry.chartType, entry.externalUrl, "adb:" + entry.adbId,
                entry.tags, entry.events, entry.notes), targetFile);
    }

    private static void writeSummaryReport(AdbExportConfig config, ExportSummary s) {
        Path reportPath = config.outputDir().resolve("export_summary.txt");
        try (PrintWriter pw = new PrintWriter(new FileWriter(reportPath.toFile(), StandardCharsets.UTF_8))) {
            pw.println("================================================================================");
            pw.println("AstroDatabank (ADB) Rodden Rating AA Batch Export Summary Report");
            pw.println("================================================================================");
            pw.println("Execution Date:        " + new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).format(new Date()));
            pw.println("Input File:            " + config.inputFile().toAbsolutePath());
            pw.println("Output Root Directory: " + config.outputDir().toAbsolutePath());
            pw.println("Calculation Baseline:  Lahiri Ayanamsa, Rahu Mean Node, English Names");
            pw.println("--------------------------------------------------------------------------------");
            pw.println("Records Filter Breakdown:");
            pw.println("  Total ADB records scanned:         " + s.totalScanned());
            pw.println("  Filtered out (Non-AA Rodden rating): " + s.filteredNonAa());
            pw.println("  Filtered out (Pre-1800 birth year): " + s.filteredPre1800());
            pw.println("  Filtered out (Missing data/coords): " + s.filteredMissingData());
            pw.println("  Total filtered out:                " + s.totalFiltered());
            pw.println("--------------------------------------------------------------------------------");
            pw.println("Export Execution Results:");
            pw.println("  Total Eligible AA records:         " + s.eligibleCount());
            pw.println("  Successfully exported (XML):       " + s.succeeded());
            pw.println("  Skipped (--skip-existing):         " + s.skipped());
            pw.println("  Failed:                            " + s.failed());
            pw.println("--------------------------------------------------------------------------------");
            pw.println("Sharding Subfolder Distribution (~1,000 files/folder):");
            for (Map.Entry<String, Integer> entry : s.shardingCounts().entrySet()) {
                pw.println("  Subfolder " + entry.getKey() + "/: " + entry.getValue() + " files");
            }
            pw.println("--------------------------------------------------------------------------------");
            if (s.failures().isEmpty()) {
                pw.println("Failures: None (100% success rate on eligible records)");
            } else {
                pw.println("Top Failure Reasons (" + s.failures().size() + " total):");
                for (int i = 0; i < Math.min(20, s.failures().size()); i++) {
                    FailureRecord f = s.failures().get(i);
                    pw.println("  - ADB " + f.adbId() + " (" + f.name() + "): " + f.reason());
                }
            }
            pw.println("--------------------------------------------------------------------------------");
            double elapsedSec = s.elapsedMs() / 1000.0;
            double msPerChart = (s.succeeded() + s.skipped() > 0) ? (double) s.elapsedMs() / (s.succeeded() + s.skipped()) : 0.0;
            pw.printf(Locale.US, "Elapsed Time: %.2f seconds (average %.2f ms/chart)\n", elapsedSec, msPerChart);
            pw.println("================================================================================");
        } catch (IOException e) {
            log.log(Level.SEVERE, "Failed to write export_summary.txt: " + e.getMessage(), e);
        }
    }

    private static class EntryData {
        String adbId;
        String displayName = "Unknown";
        String roddenRating = "";
        String rrc = "";
        String chartType = "Natal";
        Sex sex = null;
        Integer year = null;
        Integer month = null;
        Integer day = null;
        Integer hour = null;
        Integer minute = null;
        int second = 0;
        Double jdUt = null;
        Double latitude = null;
        Double longitude = null;
        String placeName = "Unknown";
        String countryName = "";
        String externalUrl = null;
        String notes = null;
        List<String> tags = new ArrayList<>();
        List<ChartEvent> events = new ArrayList<>();
    }

    private static EntryData parseEntry(XMLStreamReader reader, String adbId) throws Exception {
        EntryData entry = new EntryData();
        entry.adbId = adbId;

        String currentText = "";
        String sflName = null;
        String regularName = null;
        String shortBio = null;
        String sourceNotes = null;

        // Section tracking state
        boolean insideBData = false;
        boolean insideEvent = false;

        // Current event parsing state
        String curEvCode = null;
        String curEvNotes = null;
        Integer curEvYear = null;
        Integer curEvMonth = null;
        Integer curEvDay = null;

        while (reader.hasNext()) {
            int event = reader.next();
            if (event == XMLStreamConstants.START_ELEMENT) {
                String tag = reader.getLocalName();
                if ("bdata".equals(tag)) {
                    insideBData = true;
                } else if ("event".equals(tag)) {
                    insideEvent = true;
                    curEvCode = reader.getAttributeValue(null, "sevcode");
                    curEvNotes = reader.getAttributeValue(null, "evnotes");
                    curEvYear = null;
                    curEvMonth = null;
                    curEvDay = null;
                } else if ("roddenrating".equals(tag)) {
                    entry.rrc = reader.getAttributeValue(null, "rrc");
                } else if ("gender".equals(tag)) {
                    String csex = reader.getAttributeValue(null, "csex");
                    if ("m".equalsIgnoreCase(csex)) entry.sex = Sex.Male;
                    else if ("f".equalsIgnoreCase(csex)) entry.sex = Sex.Female;
                } else if ("datatype".equals(tag)) {
                    String sdatatype = reader.getAttributeValue(null, "sdatatype");
                    if (sdatatype != null) {
                        if (sdatatype.contains("Mundane")) entry.chartType = "Mundane";
                        else if (sdatatype.contains("Event")) entry.chartType = "Event";
                    }
                } else if ("sbdate".equals(tag)) {
                    String yStr = reader.getAttributeValue(null, "iyear");
                    String mStr = reader.getAttributeValue(null, "imonth");
                    String dStr = reader.getAttributeValue(null, "iday");
                    if (insideEvent) {
                        curEvYear = parseIntSafe(yStr);
                        curEvMonth = parseIntSafe(mStr);
                        curEvDay = parseIntSafe(dStr);
                    } else if (insideBData) {
                        entry.year = parseIntSafe(yStr);
                        entry.month = parseIntSafe(mStr);
                        entry.day = parseIntSafe(dStr);
                    }
                } else if ("sbtime".equals(tag) && insideBData) {
                    entry.jdUt = parseDoubleSafe(reader.getAttributeValue(null, "jd_ut"));
                } else if ("place".equals(tag) && insideBData) {
                    String slati = reader.getAttributeValue(null, "slati");
                    String slong = reader.getAttributeValue(null, "slong");
                    entry.latitude = parseLatitude(slati);
                    entry.longitude = parseLongitude(slong);
                }
                currentText = "";
            } else if (event == XMLStreamConstants.CHARACTERS) {
                currentText += reader.getText();
            } else if (event == XMLStreamConstants.END_ELEMENT) {
                String tag = reader.getLocalName();
                String trimmed = currentText.trim();

                if ("bdata".equals(tag)) {
                    insideBData = false;
                } else if ("roddenrating".equals(tag)) {
                    entry.roddenRating = trimmed;
                } else if ("sflname".equals(tag)) {
                    sflName = trimmed;
                } else if ("name".equals(tag) && regularName == null) {
                    regularName = trimmed;
                } else if ("sbtime".equals(tag) && insideBData) {
                    int[] timeParts = parseTimeSafe(trimmed);
                    if (timeParts != null) {
                        entry.hour = timeParts[0];
                        entry.minute = timeParts[1];
                        entry.second = timeParts[2];
                    }
                } else if ("place".equals(tag) && insideBData) {
                    if (!trimmed.isEmpty()) entry.placeName = trimmed;
                } else if ("country".equals(tag) && insideBData) {
                    if (!trimmed.isEmpty()) entry.countryName = trimmed;
                } else if ("adb_link".equals(tag)) {
                    if (!trimmed.isEmpty()) entry.externalUrl = trimmed;
                } else if ("shortbiography".equals(tag)) {
                    shortBio = trimmed;
                } else if ("sourcenotes".equals(tag)) {
                    sourceNotes = trimmed;
                } else if ("category".equals(tag)) {
                    String norm = normalizeTag(trimmed);
                    if (norm != null && !entry.tags.contains(norm)) {
                        entry.tags.add(norm);
                    }
                } else if ("event".equals(tag)) {
                    insideEvent = false;
                    if (curEvYear != null && curEvYear > 0) {
                        int m = (curEvMonth != null) ? curEvMonth : 0;
                        int d = (curEvDay != null) ? curEvDay : 0;
                        String precision;
                        String dateIso;
                        if (m > 0 && d > 0) {
                            precision = "day";
                            dateIso = String.format(Locale.US, "%04d-%02d-%02d", curEvYear, m, d);
                        } else if (m > 0) {
                            precision = "month";
                            dateIso = String.format(Locale.US, "%04d-%02d-01", curEvYear, m);
                        } else {
                            precision = "year";
                            dateIso = String.format(Locale.US, "%04d-01-01", curEvYear);
                        }
                        String evType = mapEventType(curEvCode);
                        String desc = (curEvNotes != null && !curEvNotes.trim().isEmpty())
                                ? curEvNotes.trim() : (curEvCode != null ? curEvCode.trim() : "");
                        entry.events.add(new ChartEvent(evType, dateIso, precision, desc));
                    }
                    curEvCode = null;
                    curEvNotes = null;
                } else if ("adb_entry".equals(tag)) {
                    break;
                }
            }
        }

        if (sflName != null && !sflName.isEmpty()) {
            entry.displayName = sflName;
        } else if (regularName != null && !regularName.isEmpty()) {
            if (regularName.contains(",")) {
                String[] parts = regularName.split(",", 2);
                entry.displayName = (parts[1].trim() + " " + parts[0].trim()).trim();
            } else {
                entry.displayName = regularName;
            }
        }

        StringBuilder notesBuilder = new StringBuilder();
        if (shortBio != null && !shortBio.isEmpty()) {
            notesBuilder.append(shortBio);
        }
        if (sourceNotes != null && !sourceNotes.isEmpty()) {
            if (notesBuilder.length() > 0) notesBuilder.append("\n\nSource Notes:\n");
            notesBuilder.append(sourceNotes);
        }
        entry.notes = notesBuilder.toString();

        return entry;
    }

    public static void main(String[] args) {
        Path input = Path.of("/Users/mukunds100/MyDocs/Astrology/Astrobank-Database/c_sample.xml");
        Path output = Path.of("AstroDatabank-AA-XML");
        boolean skipExisting = false;
        int minYear = 1800;
        int maxYear = 2200;
        int shardSize = 1000;
        int limit = 0;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if ("--input".equals(arg) && i + 1 < args.length) {
                input = Path.of(args[++i]);
            } else if ("--out".equals(arg) && i + 1 < args.length) {
                output = Path.of(args[++i]);
            } else if ("--skip-existing".equals(arg)) {
                skipExisting = true;
            } else if ("--min-year".equals(arg) && i + 1 < args.length) {
                minYear = Integer.parseInt(args[++i]);
            } else if ("--max-year".equals(arg) && i + 1 < args.length) {
                maxYear = Integer.parseInt(args[++i]);
            } else if ("--shard-size".equals(arg) && i + 1 < args.length) {
                shardSize = Integer.parseInt(args[++i]);
            } else if ("--limit".equals(arg) && i + 1 < args.length) {
                limit = Integer.parseInt(args[++i]);
            }
        }

        AdbExportConfig config = new AdbExportConfig(input, output, skipExisting, minYear, maxYear, shardSize, limit);
        AdbBatchExporter exporter = new AdbBatchExporter();
        exporter.runExport(config, System.out);
    }
}
