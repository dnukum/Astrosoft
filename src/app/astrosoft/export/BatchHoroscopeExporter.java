package app.astrosoft.export;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import app.astrosoft.consts.Ayanamsa;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.RahuNode;
import app.astrosoft.core.Horoscope;
import app.astrosoft.pref.AstrosoftPref;
import app.astrosoft.ui.AstroSoft;

/**
 * Single-threaded, headless batch horoscope exporter service.
 * Designed for CLI use and future Swing UI integration without UI dependencies.
 */
public class BatchHoroscopeExporter {

    private static final Logger log = Logger.getLogger(BatchHoroscopeExporter.class.getName());

    public enum OverwriteMode {
        PROMPT,
        YES_TO_ALL,
        NO_TO_ALL
    }

    public enum ConflictDecision {
        YES,
        NO,
        NO_TO_ALL,
        YES_TO_ALL
    }

    @FunctionalInterface
    public interface ConflictResolver {
        ConflictDecision resolve(String chartStem, List<Path> existingFiles);
    }

    public record BatchExportConfig(
            List<Path> inputs,
            Path outputDir,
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

    public static final class OutputCollisionException extends RuntimeException {
        public OutputCollisionException(String message) {
            super(message);
        }
    }

    private record ExportJob(Path sourceFile, Path targetBasePath, String stem, String relativeSourcePath) {}

    public BatchExportSummary export(BatchExportConfig config, ConflictResolver resolver, PrintStream out, PrintStream err) {
        long startNanos = System.nanoTime();
        List<ExportJob> jobs = discoverJobs(config);

        if (jobs.isEmpty()) {
            if (out != null) {
                out.println("No .ash files found.");
            }
            long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;
            return new BatchExportSummary(0, 0, 0, 0, List.of(), elapsedMs);
        }

        int succeeded = 0;
        int skipped = 0;
        int failed = 0;
        List<FailureRecord> failures = new ArrayList<>();
        Map<String, int[]> perCategoryStats = new TreeMap<>();
        for (ExportJob job : jobs) {
            String cat = extractCategory(job.relativeSourcePath());
            perCategoryStats.computeIfAbsent(cat, k -> new int[4])[0]++;
        }
        OverwriteMode activeMode = config.initialOverwriteMode() != null
                ? config.initialOverwriteMode()
                : OverwriteMode.NO_TO_ALL;

        AstrosoftPref pref = AstroSoft.getPreferences();
        pref.setTemporaryOverrides(Language.ENGLISH, config.ayanamsa(), config.rahuNode());
        try {
            int total = jobs.size();
            for (int i = 0; i < total; i++) {
                ExportJob job = jobs.get(i);
                int index = i + 1;

                List<Path> targetFiles = targetOutputFiles(job.targetBasePath(), config);
                List<Path> existingFiles = new ArrayList<>();
                for (Path p : targetFiles) {
                    if (Files.exists(p)) {
                        existingFiles.add(p);
                    }
                }

                if (!existingFiles.isEmpty()) {
                    boolean shouldOverwrite;
                    if (activeMode == OverwriteMode.YES_TO_ALL) {
                        shouldOverwrite = true;
                    } else if (activeMode == OverwriteMode.NO_TO_ALL) {
                        shouldOverwrite = false;
                    } else {
                        ConflictDecision decision = (resolver != null)
                                ? resolver.resolve(job.stem(), existingFiles)
                                : ConflictDecision.NO_TO_ALL;
                        if (decision == ConflictDecision.YES_TO_ALL) {
                            activeMode = OverwriteMode.YES_TO_ALL;
                            shouldOverwrite = true;
                        } else if (decision == ConflictDecision.YES) {
                            shouldOverwrite = true;
                        } else if (decision == ConflictDecision.NO) {
                            shouldOverwrite = false;
                        } else {
                            activeMode = OverwriteMode.NO_TO_ALL;
                            shouldOverwrite = false;
                        }
                    }

                    if (!shouldOverwrite) {
                        skipped++;
                        String cat = extractCategory(job.relativeSourcePath());
                        perCategoryStats.computeIfAbsent(cat, k -> new int[4])[2]++;
                        if (out != null) {
                            out.println("[" + index + "/" + total + "] Skipped (exists): " + job.sourceFile().getFileName());
                        }
                        continue;
                    }
                }

                Horoscope horoscope = null;
                try {
                    Path parentDir = job.targetBasePath().getParent();
                    if (parentDir != null) {
                        Files.createDirectories(parentDir);
                    }

                    horoscope = Horoscope.createFromFileReadOnly(job.sourceFile().toString());
                    if (horoscope == null) {
                        throw new IllegalArgumentException("Failed to parse .ash file");
                    }

                    if (job.relativeSourcePath() != null) {
                        horoscope.setFilePath(job.relativeSourcePath());
                    }

                    if (horoscope.getBirthData() != null) {
                        String currentName = horoscope.getBirthData().name();
                        if (currentName == null || currentName.trim().isEmpty()) {
                            horoscope.getBirthData().setName(job.stem());
                        }
                    }

                    AstrosoftExporter.exportSync(
                            AstrosoftExporter.Type.Horosocope,
                            horoscope,
                            job.targetBasePath().toString(),
                            config.exportPdf(),
                            config.exportMd(),
                            config.exportXml()
                    );

                    succeeded++;
                    String cat = extractCategory(job.relativeSourcePath());
                    perCategoryStats.computeIfAbsent(cat, k -> new int[4])[1]++;
                    if (out != null) {
                        out.println("[" + index + "/" + total + "] Exported: " + job.sourceFile().getFileName()
                                + " -> " + formatOutputNames(targetFiles));
                    }
                } catch (Exception e) {
                    failed++;
                    String cat = extractCategory(job.relativeSourcePath());
                    perCategoryStats.computeIfAbsent(cat, k -> new int[4])[3]++;
                    String msg = (e.getMessage() != null && !e.getMessage().isEmpty())
                            ? e.getMessage()
                            : e.getClass().getSimpleName();
                    failures.add(new FailureRecord(job.sourceFile(), msg));
                    log.log(Level.WARNING, "Batch export failed for " + job.sourceFile(), e);
                    if (err != null) {
                        err.println("[" + index + "/" + total + "] FAILED: " + job.sourceFile().getFileName() + " (" + msg + ")");
                    }
                } finally {
                    if (horoscope != null) {
                        pref.removePreferenceChangeListener(horoscope);
                    }
                }
            }
        } finally {
            pref.clearTemporaryOverrides();
        }

        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;
        String summaryText = formatSummaryReport(config, jobs.size(), succeeded, skipped, failed, perCategoryStats, failures, elapsedMs);

        if (out != null) {
            out.print(summaryText);
        }

        if (config.outputDir() != null) {
            try {
                Path summaryFile = config.outputDir().resolve("export_summary.txt");
                Files.createDirectories(config.outputDir());
                Files.writeString(summaryFile, summaryText);
            } catch (IOException e) {
                log.log(Level.WARNING, "Failed to write export_summary.txt", e);
            }
        }

        return new BatchExportSummary(jobs.size(), succeeded, skipped, failed, List.copyOf(failures), elapsedMs);
    }

    private List<ExportJob> discoverJobs(BatchExportConfig config) {
        Map<Path, Path> discoveredToRoot = new LinkedHashMap<>();

        for (Path rawInput : config.inputs()) {
            Path input = normalizePath(rawInput);
            if (Files.isDirectory(input)) {
                int maxDepth = config.recursive() ? Integer.MAX_VALUE : 1;
                try {
                    Files.walkFileTree(input, EnumSet.noneOf(FileVisitOption.class), maxDepth, new SimpleFileVisitor<Path>() {
                        @Override
                        public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                            if (!dir.equals(input)) {
                                Path name = dir.getFileName();
                                if (name != null && name.toString().startsWith(".")) {
                                    log.fine("Skipping hidden directory: " + dir);
                                    return FileVisitResult.SKIP_SUBTREE;
                                }
                            }
                            return FileVisitResult.CONTINUE;
                        }

                        @Override
                        public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                            if (attrs.isRegularFile() && isAshFile(file)) {
                                Path canonical = canonicalize(file);
                                discoveredToRoot.putIfAbsent(canonical, input);
                            } else {
                                log.fine("Ignoring non-.ash file: " + file);
                            }
                            return FileVisitResult.CONTINUE;
                        }

                        @Override
                        public FileVisitResult visitFileFailed(Path file, IOException exc) {
                            log.log(Level.WARNING, "Cannot access path during scan: " + file, exc);
                            return FileVisitResult.CONTINUE;
                        }
                    });
                } catch (IOException e) {
                    log.log(Level.WARNING, "Error walking directory: " + input, e);
                }
            } else if (Files.isRegularFile(input) && isAshFile(input)) {
                Path canonical = canonicalize(input);
                discoveredToRoot.putIfAbsent(canonical, null);
            }
        }

        List<Map.Entry<Path, Path>> sorted = new ArrayList<>(discoveredToRoot.entrySet());
        sorted.sort(Comparator.comparing(e -> e.getKey().toString()));

        List<ExportJob> jobs = new ArrayList<>(sorted.size());
        Map<Path, Path> targetCollisionCheck = new LinkedHashMap<>();

        for (Map.Entry<Path, Path> entry : sorted) {
            Path ashFile = entry.getKey();
            Path inputRoot = entry.getValue();
            String stem = stripAshExtension(ashFile.getFileName().toString());
            Path targetBase = computeTargetBasePath(ashFile, inputRoot, stem, config);
            Path normalizedTarget = targetBase.toAbsolutePath().normalize();

            Path existingSource = targetCollisionCheck.putIfAbsent(normalizedTarget, ashFile);
            if (existingSource != null) {
                throw new OutputCollisionException(
                        "Output path collision at '" + normalizedTarget + "' between '" + existingSource + "' and '" + ashFile + "'");
            }

            String relSource;
            if (config.recursive() && inputRoot != null) {
                Path canonicalRoot = canonicalize(inputRoot);
                if (ashFile.startsWith(canonicalRoot)) {
                    relSource = canonicalRoot.relativize(ashFile).toString();
                } else {
                    relSource = ashFile.getFileName().toString();
                }
            } else {
                relSource = ashFile.toString();
            }

            jobs.add(new ExportJob(ashFile, normalizedTarget, stem, relSource));
        }

        return jobs;
    }

    private static String extractCategory(String relPath) {
        if (relPath == null || relPath.isEmpty()) {
            return "Root";
        }
        int slashIdx = relPath.indexOf('/');
        if (slashIdx == -1) {
            slashIdx = relPath.indexOf('\\');
        }
        if (slashIdx > 0) {
            return relPath.substring(0, slashIdx);
        }
        return "Root";
    }

    private static String formatSummaryReport(
            BatchExportConfig config,
            int totalDiscovered,
            int succeeded,
            int skipped,
            int failed,
            Map<String, int[]> perCategoryStats,
            List<FailureRecord> failures,
            long elapsedMs
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("================================================================================\n");
        sb.append("Astrosoft Batch Horoscope Export Summary\n");
        sb.append("================================================================================\n");
        if (config.outputDir() != null) {
            sb.append("Output Directory: ").append(config.outputDir().toAbsolutePath().normalize()).append("\n");
        }
        sb.append(String.format(Locale.US, "Elapsed Time:     %.2fs\n", elapsedMs / 1000.0));
        sb.append("\nPer-Category / Per-Year Breakdown:\n");
        sb.append("  Category | Found | Exported | Skipped | Failed\n");
        sb.append("  ---------+-------+----------+---------+-------\n");
        for (Map.Entry<String, int[]> entry : perCategoryStats.entrySet()) {
            int[] st = entry.getValue();
            sb.append(String.format(Locale.US, "  %-8s | %5d | %8d | %7d | %6d\n", entry.getKey(), st[0], st[1], st[2], st[3]));
        }
        sb.append("  ---------+-------+----------+---------+-------\n");
        sb.append(String.format(Locale.US, "  TOTAL    | %5d | %8d | %7d | %6d\n", totalDiscovered, succeeded, skipped, failed));
        sb.append("\nFailed Files (").append(failed).append("):\n");
        if (failures.isEmpty()) {
            sb.append("  None.\n");
        } else {
            for (FailureRecord fr : failures) {
                sb.append("  - ").append(fr.sourceFile()).append(" : ").append(fr.errorMessage()).append("\n");
            }
        }
        sb.append("================================================================================\n");
        sb.append(String.format(Locale.US,
                "Batch export complete in %.2fs — Total: %d, Succeeded: %d, Skipped: %d, Failed: %d\n",
                elapsedMs / 1000.0, totalDiscovered, succeeded, skipped, failed));
        return sb.toString();
    }

    private static Path computeTargetBasePath(Path ashFile, Path inputRoot, String stem, BatchExportConfig config) {
        if (config.outputDir() == null) {
            Path parent = ashFile.getParent();
            return (parent != null) ? parent.resolve(stem) : Path.of(stem);
        }
        Path outRoot = config.outputDir().toAbsolutePath().normalize();
        if (config.recursive() && inputRoot != null) {
            Path canonicalRoot = canonicalize(inputRoot);
            Path parent = ashFile.getParent();
            if (parent != null && parent.startsWith(canonicalRoot)) {
                Path relativeDir = canonicalRoot.relativize(parent);
                if (!relativeDir.toString().isEmpty()) {
                    return outRoot.resolve(relativeDir).resolve(stem);
                }
            }
        }
        return outRoot.resolve(stem);
    }

    private static List<Path> targetOutputFiles(Path targetBasePath, BatchExportConfig config) {
        List<Path> files = new ArrayList<>(3);
        String base = targetBasePath.toString();
        if (config.exportMd()) {
            files.add(Path.of(base + ".md"));
        }
        if (config.exportXml()) {
            files.add(Path.of(base + ".xml"));
        }
        if (config.exportPdf()) {
            files.add(Path.of(base + ".pdf"));
        }
        return files;
    }

    private static String formatOutputNames(List<Path> targetFiles) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < targetFiles.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(targetFiles.get(i).getFileName());
        }
        return sb.toString();
    }

    public static boolean isAshFile(Path path) {
        if (path == null || path.getFileName() == null) {
            return false;
        }
        return path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".ash");
    }

    private static String stripAshExtension(String filename) {
        if (filename.toLowerCase(Locale.ROOT).endsWith(".ash")) {
            return filename.substring(0, filename.length() - 4);
        }
        return filename;
    }

    private static Path normalizePath(Path path) {
        return path.toAbsolutePath().normalize();
    }

    private static Path canonicalize(Path path) {
        try {
            return path.toRealPath();
        } catch (IOException e) {
            return path.toAbsolutePath().normalize();
        }
    }
}
