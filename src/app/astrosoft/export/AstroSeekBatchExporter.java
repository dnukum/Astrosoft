package app.astrosoft.export;

import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;

import app.astrosoft.consts.Ayanamsa;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.RahuNode;
import app.astrosoft.consts.Sex;
import app.astrosoft.export.AdbBatchExporter.ChartSpec;
import app.astrosoft.ui.AstroSoft;

/**
 * Batch exporter for the VedAstro "15000 Famous People" dataset (Astro-Seek Rodden AA scrape,
 * {@code vedastro-org/15000-Famous-People-Birth-Date-Location}) to Phase 1+ Jyotish-DB XML.
 * <p>
 * Only the original scraped birth data is used (name, gender, birth time with UTC offset, place,
 * coordinates). No life events or tags are emitted. Records already present in a previously
 * exported collection (e.g. AstroDatabank AA) are skipped via {@code --dedupe-against}.
 */
public class AstroSeekBatchExporter {

    private static final Logger log = Logger.getLogger(AstroSeekBatchExporter.class.getName());

    public static final String SOURCE_LABEL = "vedastro-astroseek";

    private static final Pattern STD_TIME = Pattern.compile(
            "^(\\d{1,2}):(\\d{2})(?::(\\d{2}))?\\s+(\\d{1,2})/(\\d{1,2})/(\\d{4})\\s+([+-])(\\d{2}):(\\d{2})$");
    private static final Pattern JSON_STD_TIME = Pattern.compile("\"StdTime\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern JSON_LOC_NAME = Pattern.compile("\"Name\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern JSON_LON = Pattern.compile("\"Longitude\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");
    private static final Pattern JSON_LAT = Pattern.compile("\"Latitude\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");
    private static final Pattern RODDEN = Pattern.compile("['\"]rodden['\"]\\s*:\\s*['\"]([^'\"]*)['\"]");
    private static final Pattern OOXML_ESCAPE = Pattern.compile("_x([0-9A-Fa-f]{4})_");
    private static final Map<String, String> COUNTRY_ALIASES = Map.of("Italia", "Italy");

    /**
     * Dedupe tolerances. A record duplicates an existing chart when names are compatible and the local
     * birth date is equal; it is an {@code exact} match when the UTC instant and place also agree,
     * otherwise {@code data-differs} (same person, sources disagree on time zone/LMT, time or place).
     */
    static final long DEDUPE_MAX_MINUTES = 5;
    static final double DEDUPE_MAX_DEGREES = 0.5;

    public record Config(
            Path inputFile,
            Path outputDir,
            List<Path> dedupeDirs,
            boolean skipExisting,
            int minYear,
            int maxYear,
            int shardSize,
            int limit
    ) {}

    /** A parsed source row. {@code offsetMillis} is the scraped UTC offset of the local birth time. */
    public record SeekRecord(
            String key, String name, Sex sex, String rodden,
            int year, int month, int day, int hour, int minute, int second, int offsetMillis,
            String placeName, String countryName, double latitude, double longitude
    ) {
        long epochMinute() {
            return OffsetDateTime.parse(AdbBatchExporter.formatIsoDateTime(
                    year, month, day, hour, minute, second, offsetMillis)).toEpochSecond() / 60;
        }
    }

    /** Identity of a chart in an existing collection used for dedupe. */
    public record ExistingChart(String sourceFile, String name, LocalDate localDate, long epochMinute,
                                double latitude, double longitude) {}

    public enum MatchKind { NONE, EXACT, DATA_DIFFERS }

    // ------------------------------------------------------------------ parsing helpers

    /** Decodes OOXML {@code _xHHHH_} escapes; carriage returns are dropped. */
    public static String decodeOoxml(String s) {
        if (s == null || s.indexOf("_x") < 0) return s;
        Matcher m = OOXML_ESCAPE.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            char c = (char) Integer.parseInt(m.group(1), 16);
            m.appendReplacement(sb, c == '\r' ? "" : Matcher.quoteReplacement(String.valueOf(c)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /**
     * Repairs UTF-8 text that was mis-decoded as Mac Roman (e.g. {@code "Fran√ßois"} -> {@code "François"}).
     * Returns the input unchanged when it is not such mojibake.
     */
    public static String fixMacRomanMojibake(String s) {
        if (s == null || s.chars().allMatch(c -> c < 128)) return s;
        try {
            ByteBuffer bytes = Charset.forName("x-MacRoman").newEncoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .encode(CharBuffer.wrap(s));
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(bytes).toString();
        } catch (CharacterCodingException e) {
            return s;
        }
    }

    private static String jsonString(Pattern p, String json) {
        Matcher m = p.matcher(json);
        if (!m.find()) return null;
        String raw = m.group(1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\\' && i + 1 < raw.length()) {
                char n = raw.charAt(++i);
                switch (n) {
                    case 'u' -> {
                        if (i + 4 < raw.length()) {
                            sb.append((char) Integer.parseInt(raw.substring(i + 1, i + 5), 16));
                            i += 4;
                        }
                    }
                    case 'n' -> sb.append('\n');
                    case 't' -> sb.append('\t');
                    case 'r' -> { }
                    default -> sb.append(n);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static Double jsonNumber(Pattern p, String json) {
        Matcher m = p.matcher(json);
        return m.find() ? Double.valueOf(m.group(1)) : null;
    }

    /**
     * Parses one spreadsheet row ({@code RowKey, BirthTime, Gender, Name, Notes}).
     *
     * @throws IllegalArgumentException with a human-readable reason when the row lacks valid birth data
     */
    public static SeekRecord parseRow(String key, String birthTimeJson, String gender, String name, String notes) {
        String cleanName = fixMacRomanMojibake(decodeOoxml(name == null ? "" : name)).trim();
        String cleanKey = fixMacRomanMojibake(decodeOoxml(key == null ? "" : key)).trim();
        if (cleanName.isEmpty() || cleanKey.isEmpty()) throw new IllegalArgumentException("missing name/key");

        Matcher rm = RODDEN.matcher(notes == null ? "" : notes);
        String rodden = rm.find() ? rm.group(1).trim() : "";

        String json = decodeOoxml(birthTimeJson == null ? "" : birthTimeJson);
        String stdTime = jsonString(JSON_STD_TIME, json);
        String locName = jsonString(JSON_LOC_NAME, json);
        Double lon = jsonNumber(JSON_LON, json);
        Double lat = jsonNumber(JSON_LAT, json);
        if (stdTime == null) throw new IllegalArgumentException("missing birth time");
        if (lat == null || lon == null || Math.abs(lat) > 90 || Math.abs(lon) > 180) {
            throw new IllegalArgumentException("missing/invalid coordinates");
        }
        locName = locName == null ? "" : fixMacRomanMojibake(locName).trim();
        if (locName.isEmpty() || "Empty".equalsIgnoreCase(locName)) {
            throw new IllegalArgumentException("placeholder location (scrape failure)");
        }

        Matcher tm = STD_TIME.matcher(stdTime.trim());
        if (!tm.matches()) throw new IllegalArgumentException("unparseable birth time: " + stdTime);
        int hour = Integer.parseInt(tm.group(1));
        int minute = Integer.parseInt(tm.group(2));
        int second = tm.group(3) == null ? 0 : Integer.parseInt(tm.group(3));
        int day = Integer.parseInt(tm.group(4));
        int month = Integer.parseInt(tm.group(5));
        int year = Integer.parseInt(tm.group(6));
        int offMinutes = Integer.parseInt(tm.group(8)) * 60 + Integer.parseInt(tm.group(9));
        if ("-".equals(tm.group(7))) offMinutes = -offMinutes;
        try {
            LocalDate.of(year, month, day);
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("invalid birth date: " + stdTime);
        }
        if (hour > 23 || minute > 59 || second > 59) throw new IllegalArgumentException("invalid birth time: " + stdTime);

        String place = locName;
        String country = "";
        int lastComma = locName.lastIndexOf(',');
        if (lastComma > 0) {
            place = locName.substring(0, lastComma).trim();
            country = locName.substring(lastComma + 1).trim();
            country = COUNTRY_ALIASES.getOrDefault(country, country);
        }

        Sex sex = "Male".equalsIgnoreCase(gender) ? Sex.Male : "Female".equalsIgnoreCase(gender) ? Sex.Female : null;

        return new SeekRecord(cleanKey, cleanName, sex, rodden, year, month, day, hour, minute, second,
                offMinutes * 60_000, place, country, lat, lon);
    }

    /** Reads all rows of the first worksheet of an .xlsx file (shared + inline strings only). */
    public static List<List<String>> readXlsx(Path xlsx) throws Exception {
        XMLInputFactory factory = newSafeFactory();
        List<String> shared = new ArrayList<>();
        List<List<String>> rows = new ArrayList<>();
        try (ZipFile zip = new ZipFile(xlsx.toFile())) {
            ZipEntry ss = zip.getEntry("xl/sharedStrings.xml");
            if (ss != null) {
                try (InputStream in = zip.getInputStream(ss)) {
                    XMLStreamReader r = factory.createXMLStreamReader(in, "UTF-8");
                    StringBuilder cur = null;
                    boolean inT = false;
                    while (r.hasNext()) {
                        int ev = r.next();
                        if (ev == XMLStreamConstants.START_ELEMENT) {
                            if ("si".equals(r.getLocalName())) cur = new StringBuilder();
                            else if ("t".equals(r.getLocalName())) inT = true;
                        } else if (ev == XMLStreamConstants.CHARACTERS && inT && cur != null) {
                            cur.append(r.getText());
                        } else if (ev == XMLStreamConstants.END_ELEMENT) {
                            if ("t".equals(r.getLocalName())) inT = false;
                            else if ("si".equals(r.getLocalName()) && cur != null) shared.add(cur.toString());
                        }
                    }
                }
            }
            ZipEntry sheet = zip.getEntry("xl/worksheets/sheet1.xml");
            if (sheet == null) throw new IOException("xl/worksheets/sheet1.xml not found in " + xlsx);
            try (InputStream in = zip.getInputStream(sheet)) {
                XMLStreamReader r = factory.createXMLStreamReader(in, "UTF-8");
                List<String> row = null;
                String cellType = null;
                int cellCol = 0;
                StringBuilder val = null;
                while (r.hasNext()) {
                    int ev = r.next();
                    if (ev == XMLStreamConstants.START_ELEMENT) {
                        String tag = r.getLocalName();
                        if ("row".equals(tag)) {
                            row = new ArrayList<>();
                        } else if ("c".equals(tag)) {
                            cellType = r.getAttributeValue(null, "t");
                            cellCol = columnIndex(r.getAttributeValue(null, "r"), row == null ? 0 : row.size());
                            val = new StringBuilder();
                        }
                    } else if (ev == XMLStreamConstants.CHARACTERS && val != null) {
                        val.append(r.getText());
                    } else if (ev == XMLStreamConstants.END_ELEMENT) {
                        String tag = r.getLocalName();
                        if ("c".equals(tag) && row != null) {
                            String text = val.toString();
                            if ("s".equals(cellType) && !text.isBlank()) text = shared.get(Integer.parseInt(text.trim()));
                            while (row.size() < cellCol) row.add("");
                            row.add(text);
                            val = null;
                        } else if ("row".equals(tag) && row != null) {
                            rows.add(row);
                            row = null;
                        }
                    }
                }
            }
        }
        return rows;
    }

    private static int columnIndex(String cellRef, int fallback) {
        if (cellRef == null) return fallback;
        int col = 0;
        for (char c : cellRef.toCharArray()) {
            if (!Character.isLetter(c)) break;
            col = col * 26 + (Character.toUpperCase(c) - 'A' + 1);
        }
        return col == 0 ? fallback : col - 1;
    }

    private static XMLInputFactory newSafeFactory() {
        XMLInputFactory factory = XMLInputFactory.newInstance();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        return factory;
    }

    // ------------------------------------------------------------------ dedupe

    static Set<String> nameTokens(String name) {
        String ascii = Normalizer.normalize(name == null ? "" : name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        Set<String> tokens = new HashSet<>();
        for (String t : ascii.split("[^a-z0-9]+")) {
            if (t.length() >= 2) tokens.add(t);
        }
        return tokens;
    }

    /** Names are compatible when one token set contains the other or their Jaccard overlap is at least 0.5. */
    public static boolean namesCompatible(String a, String b) {
        Set<String> ta = nameTokens(a);
        Set<String> tb = nameTokens(b);
        if (ta.isEmpty() || tb.isEmpty()) return false;
        if (ta.containsAll(tb) || tb.containsAll(ta)) return true;
        Set<String> inter = new HashSet<>(ta);
        inter.retainAll(tb);
        Set<String> union = new HashSet<>(ta);
        union.addAll(tb);
        return inter.size() * 2 >= union.size();
    }

    public static MatchKind matchKind(SeekRecord r, ExistingChart e) {
        if (!LocalDate.of(r.year(), r.month(), r.day()).equals(e.localDate()) || !namesCompatible(r.name(), e.name())) {
            return MatchKind.NONE;
        }
        boolean exact = Math.abs(r.epochMinute() - e.epochMinute()) <= DEDUPE_MAX_MINUTES
                && Math.abs(r.latitude() - e.latitude()) <= DEDUPE_MAX_DEGREES
                && Math.abs(r.longitude() - e.longitude()) <= DEDUPE_MAX_DEGREES;
        return exact ? MatchKind.EXACT : MatchKind.DATA_DIFFERS;
    }

    /** Loads chart identities (Name, Birth DateTime ISO, Latitude, Longitude) from every XML under {@code dir}. */
    public static List<ExistingChart> loadExistingCharts(Path dir) throws IOException {
        List<ExistingChart> charts = new ArrayList<>();
        XMLInputFactory factory = newSafeFactory();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(dir)) {
            files = walk.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".xml")).sorted().toList();
        }
        for (Path f : files) {
            Map<String, String> info = new HashMap<>();
            try (InputStream in = Files.newInputStream(f)) {
                XMLStreamReader r = factory.createXMLStreamReader(in, "UTF-8");
                String infoName = null;
                StringBuilder text = new StringBuilder();
                while (r.hasNext()) {
                    int ev = r.next();
                    if (ev == XMLStreamConstants.START_ELEMENT && "Information".equals(r.getLocalName())) {
                        infoName = r.getAttributeValue(null, "Name");
                        text.setLength(0);
                    } else if (ev == XMLStreamConstants.CHARACTERS && infoName != null) {
                        text.append(r.getText());
                    } else if (ev == XMLStreamConstants.END_ELEMENT) {
                        if ("Information".equals(r.getLocalName()) && infoName != null) {
                            info.putIfAbsent(infoName.trim(), text.toString().trim());
                            infoName = null;
                        } else if ("Horoscope-Information".equals(r.getLocalName())) {
                            break;
                        }
                    }
                }
                OffsetDateTime birth = OffsetDateTime.parse(info.get("Birth DateTime ISO"));
                charts.add(new ExistingChart(info.getOrDefault("Source File", f.getFileName().toString()),
                        info.get("Name"), birth.toLocalDate(), birth.toEpochSecond() / 60,
                        Double.parseDouble(info.get("Latitude")),
                        Double.parseDouble(info.get("Longitude"))));
            } catch (Exception e) {
                log.warning("Dedupe index: skipping unreadable chart " + f + ": " + e.getMessage());
            }
        }
        return charts;
    }

    // ------------------------------------------------------------------ export

    public record Summary(
            int totalScanned, int filteredNonAa, int filteredYear, int filteredMissingData,
            int duplicates, int succeeded, int skipped, int failed,
            Map<MatchKind, Integer> duplicateKinds,
            Map<String, Integer> missingReasons, Map<String, Integer> shardingCounts,
            List<String> failures, long elapsedMs, int dedupeIndexSize
    ) {}

    public Summary runExport(Config config, PrintStream out) throws Exception {
        long start = System.nanoTime();
        Files.createDirectories(config.outputDir());
        AstroSoft.getPreferences().setTemporaryOverrides(Language.ENGLISH, Ayanamsa.LAHARI, RahuNode.MEAN);

        Map<Long, List<ExistingChart>> byDay = new HashMap<>();
        int indexSize = 0;
        for (Path d : config.dedupeDirs()) {
            for (ExistingChart c : loadExistingCharts(d)) {
                byDay.computeIfAbsent(Math.floorDiv(c.epochMinute(), 1440L), k -> new ArrayList<>()).add(c);
                indexSize++;
            }
        }
        if (out != null) out.println("Dedupe index: " + indexSize + " existing charts");

        List<List<String>> rows = readXlsx(config.inputFile());
        int totalScanned = 0, nonAa = 0, yearOut = 0, missing = 0, dups = 0, ok = 0, skipped = 0, failed = 0, eligible = 0;
        Map<String, Integer> missingReasons = new LinkedHashMap<>();
        Map<String, Integer> shards = new LinkedHashMap<>();
        Map<MatchKind, Integer> dupKinds = new java.util.EnumMap<>(MatchKind.class);
        List<String> failures = new ArrayList<>();

        Path dupReport = config.outputDir().resolve("dedupe_matches.csv");
        try (PrintWriter dupOut = new PrintWriter(new FileWriter(dupReport.toFile(), StandardCharsets.UTF_8))) {
            dupOut.println("match_kind,seek_key,seek_name,seek_birth_iso,seek_lat,seek_lon,existing_source_file,existing_name,delta_minutes,existing_lat,existing_lon");
            for (int i = 1; i < rows.size(); i++) {
                List<String> row = rows.get(i);
                if (row.stream().allMatch(String::isBlank)) continue;
                totalScanned++;
                String key = cell(row, 0);
                SeekRecord rec;
                try {
                    rec = parseRow(key, cell(row, 1), cell(row, 2), cell(row, 3), cell(row, 4));
                } catch (IllegalArgumentException e) {
                    missing++;
                    String reason = e.getMessage().replaceAll(":.*", "");
                    missingReasons.merge(reason, 1, Integer::sum);
                    log.fine("Row " + key + " skipped: " + e.getMessage());
                    continue;
                }
                if (!"AA".equalsIgnoreCase(rec.rodden())) { nonAa++; continue; }
                if (rec.year() < config.minYear() || rec.year() > config.maxYear()) { yearOut++; continue; }

                Map.Entry<MatchKind, ExistingChart> match = findMatch(rec, byDay);
                if (match != null) {
                    dups++;
                    ExistingChart e = match.getValue();
                    dupOut.println(String.join(",", match.getKey().name().toLowerCase(Locale.ROOT).replace('_', '-'),
                            csv(rec.key()), csv(rec.name()), csv(isoOf(rec)),
                            String.valueOf(rec.latitude()), String.valueOf(rec.longitude()),
                            csv(e.sourceFile()), csv(e.name()), String.valueOf(rec.epochMinute() - e.epochMinute()),
                            String.valueOf(e.latitude()), String.valueOf(e.longitude())));
                    dupKinds.merge(match.getKey(), 1, Integer::sum);
                    continue;
                }

                if (config.limit() > 0 && ok >= config.limit()) break;

                String shard = String.format(Locale.ROOT, "%02d", eligible++ / config.shardSize());
                String chartId = chartIdFor(rec.key());
                Path target = config.outputDir().resolve(shard).resolve(
                        "VAS_" + AdbBatchExporter.sanitizeFilename(rec.key()) + "_" + chartId.substring(0, 8) + ".xml");
                if (config.skipExisting() && Files.exists(target) && Files.size(target) > 0) {
                    skipped++;
                    shards.merge(shard, 1, Integer::sum);
                    continue;
                }
                try {
                    Files.createDirectories(target.getParent());
                    AdbBatchExporter.writeChart(toSpec(rec, chartId), target);
                    ok++;
                    shards.merge(shard, 1, Integer::sum);
                    if (out != null && ok % 1000 == 0) out.println("Exported " + ok + " charts...");
                } catch (Exception ex) {
                    failed++;
                    failures.add(rec.key() + " (" + rec.name() + "): " + ex.getMessage());
                    log.log(Level.SEVERE, "Failed exporting " + rec.key() + ": " + ex.getMessage(), ex);
                }
            }
        }

        Summary s = new Summary(totalScanned, nonAa, yearOut, missing, dups, ok, skipped, failed,
                dupKinds, missingReasons, shards, failures, (System.nanoTime() - start) / 1_000_000L, indexSize);
        writeSummary(config, s);
        if (out != null) {
            out.printf(Locale.US, "Done in %.1fs: scanned=%d nonAA=%d yearOut=%d missing=%d duplicates=%d exported=%d skipped=%d failed=%d%n",
                    s.elapsedMs() / 1000.0, totalScanned, nonAa, yearOut, missing, dups, ok, skipped, failed);
        }
        return s;
    }

    public static String chartIdFor(String key) {
        return AdbBatchExporter.generateUuidV5(AdbBatchExporter.NAMESPACE_DNS, SOURCE_LABEL + ":" + key).toString();
    }

    static ChartSpec toSpec(SeekRecord r, String chartId) {
        String notes = "Birth data: Astro-Seek famous people database (Rodden rating " + r.rodden().toUpperCase(Locale.ROOT)
                + "), via VedAstro dataset vedastro-org/15000-Famous-People-Birth-Date-Location (record key "
                + r.key() + ").";
        return new ChartSpec(chartId, r.name(), r.sex(),
                r.year(), r.month(), r.day(), r.hour(), r.minute(), r.second(), r.offsetMillis(),
                r.placeName(), r.countryName(), r.latitude(), r.longitude(),
                "Natal", null, SOURCE_LABEL + ":" + r.key(), List.of(), List.of(), notes);
    }

    /** Returns the best match (exact preferred over data-differs), or {@code null}. */
    private static Map.Entry<MatchKind, ExistingChart> findMatch(SeekRecord rec, Map<Long, List<ExistingChart>> byDay) {
        long day = Math.floorDiv(rec.epochMinute(), 1440L);
        ExistingChart fallback = null;
        for (long d = day - 1; d <= day + 1; d++) {
            for (ExistingChart c : byDay.getOrDefault(d, List.of())) {
                MatchKind k = matchKind(rec, c);
                if (k == MatchKind.EXACT) return Map.entry(k, c);
                if (k == MatchKind.DATA_DIFFERS && fallback == null) fallback = c;
            }
        }
        return fallback == null ? null : Map.entry(MatchKind.DATA_DIFFERS, fallback);
    }

    private static String isoOf(SeekRecord r) {
        return AdbBatchExporter.formatIsoDateTime(r.year(), r.month(), r.day(), r.hour(), r.minute(), r.second(), r.offsetMillis());
    }

    private static String cell(List<String> row, int i) {
        return i < row.size() ? row.get(i) : "";
    }

    private static String csv(String s) {
        String v = s == null ? "" : s;
        return (v.contains(",") || v.contains("\"") || v.contains("\n")) ? "\"" + v.replace("\"", "\"\"") + "\"" : v;
    }

    private static void writeSummary(Config c, Summary s) {
        Path report = c.outputDir().resolve("export_summary.txt");
        String line = "=".repeat(80);
        String thin = "-".repeat(80);
        try (PrintWriter pw = new PrintWriter(new FileWriter(report.toFile(), StandardCharsets.UTF_8))) {
            pw.println(line);
            pw.println("VedAstro / Astro-Seek Rodden AA Batch Export Summary (source label: " + SOURCE_LABEL + ")");
            pw.println(line);
            pw.println("Execution Date:        " + new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).format(new Date()));
            pw.println("Input File:            " + c.inputFile().toAbsolutePath());
            pw.println("Output Root Directory: " + c.outputDir().toAbsolutePath());
            pw.println("Dedupe Against:        " + c.dedupeDirs() + " (" + s.dedupeIndexSize() + " charts)");
            pw.println("Calculation Baseline:  Lahiri Ayanamsa, Rahu Mean Node, English Names");
            pw.println("Content Policy:        Original scraped birth data only; no life events or tags emitted");
            pw.println(thin);
            pw.printf(Locale.US, "  Total records scanned:               %,d%n", s.totalScanned());
            pw.printf(Locale.US, "  Filtered out (missing/invalid data): %,d%n", s.filteredMissingData());
            for (Map.Entry<String, Integer> e : s.missingReasons().entrySet()) {
                pw.printf(Locale.US, "      - %s: %,d%n", e.getKey(), e.getValue());
            }
            pw.printf(Locale.US, "  Filtered out (Non-AA Rodden rating): %,d%n", s.filteredNonAa());
            pw.printf(Locale.US, "  Filtered out (outside %d-%d):      %,d%n", c.minYear(), c.maxYear(), s.filteredYear());
            pw.printf(Locale.US, "  Skipped (duplicate of existing):     %,d   (see dedupe_matches.csv)%n", s.duplicates());
            pw.printf(Locale.US, "      - exact (same instant and place): %,d%n", s.duplicateKinds().getOrDefault(MatchKind.EXACT, 0));
            pw.printf(Locale.US, "      - data-differs (same name and date): %,d%n", s.duplicateKinds().getOrDefault(MatchKind.DATA_DIFFERS, 0));
            pw.println(thin);
            pw.printf(Locale.US, "  Successfully exported (XML):         %,d%n", s.succeeded());
            pw.printf(Locale.US, "  Skipped (--skip-existing):           %,d%n", s.skipped());
            pw.printf(Locale.US, "  Failed:                              %,d%n", s.failed());
            pw.println(thin);
            pw.println("Sharding Subfolder Distribution:");
            s.shardingCounts().forEach((k, v) -> pw.println("  " + k + "/: " + v + " files"));
            pw.println(thin);
            if (s.failures().isEmpty()) {
                pw.println("Failures: None");
            } else {
                pw.println("Failures (first 20 of " + s.failures().size() + "):");
                s.failures().stream().limit(20).forEach(f -> pw.println("  - " + f));
            }
            pw.printf(Locale.US, "Elapsed Time: %.2f seconds%n", s.elapsedMs() / 1000.0);
            pw.println(line);
        } catch (IOException e) {
            log.log(Level.SEVERE, "Failed to write export_summary.txt: " + e.getMessage(), e);
        }
    }

    public static void main(String[] args) throws Exception {
        Path input = Path.of("data/vedastro-PersonList-15k.xlsx");
        Path output = Path.of("VedAstro-AstroSeek-AA-XML");
        List<Path> dedupe = new ArrayList<>();
        boolean skipExisting = false;
        int minYear = 1800, maxYear = 2200, shardSize = 1000, limit = 0;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--input" -> input = Path.of(args[++i]);
                case "--out" -> output = Path.of(args[++i]);
                case "--dedupe-against" -> dedupe.add(Path.of(args[++i]));
                case "--skip-existing" -> skipExisting = true;
                case "--min-year" -> minYear = Integer.parseInt(args[++i]);
                case "--max-year" -> maxYear = Integer.parseInt(args[++i]);
                case "--shard-size" -> shardSize = Integer.parseInt(args[++i]);
                case "--limit" -> limit = Integer.parseInt(args[++i]);
                default -> throw new IllegalArgumentException("Unknown argument: " + args[i]);
            }
        }
        new AstroSeekBatchExporter().runExport(
                new Config(input, output, dedupe, skipExisting, minYear, maxYear, shardSize, limit), System.out);
    }
}
