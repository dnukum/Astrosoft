package app.astrosoft.export;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;

import app.astrosoft.consts.Ayanamsa;
import app.astrosoft.consts.RahuNode;
import app.astrosoft.export.BatchHoroscopeExporter.BatchExportConfig;
import app.astrosoft.export.BatchHoroscopeExporter.BatchExportSummary;
import app.astrosoft.export.BatchHoroscopeExporter.ConflictDecision;
import app.astrosoft.export.BatchHoroscopeExporter.ConflictResolver;
import app.astrosoft.export.BatchHoroscopeExporter.OutputCollisionException;
import app.astrosoft.export.BatchHoroscopeExporter.OverwriteMode;

/**
 * Command-line interface for headless batch export of Astrosoft .ash files.
 */
public class BatchHoroscopeCli {

    public static final int EXIT_OK = 0;
    public static final int EXIT_PARTIAL_FAILURE = 1;
    public static final int EXIT_INVALID_ARGS = 2;

    public static boolean isCliInvocation(String[] args) {
        if (args == null || args.length == 0) {
            return false;
        }
        for (String arg : args) {
            if ("--batch".equals(arg) || "-h".equals(arg) || "--help".equals(arg)) {
                return true;
            }
        }
        return false;
    }

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        System.exit(run(args));
    }

    public static int run(String[] args) {
        boolean interactive = System.console() != null && !Boolean.getBoolean("astrosoft.test.unattended");
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        return run(args, in, System.out, System.err, interactive);
    }

    public static int run(String[] args, BufferedReader in, PrintStream out, PrintStream err, boolean interactive) {
        if (args == null || args.length == 0) {
            printUsage(err);
            return EXIT_INVALID_ARGS;
        }

        boolean showHelp = false;
        boolean recursive = false;
        boolean overwrite = false;
        boolean skipExisting = false;
        String formatSpec = "md";
        Path outputDir = null;
        Ayanamsa ayanamsa = Ayanamsa.LAHARI;
        RahuNode rahuNode = RahuNode.MEAN;
        Level logLevel = Level.SEVERE;
        List<Path> inputs = new ArrayList<>();

        try {
            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                if ("--batch".equals(arg)) {
                    continue;
                } else if ("-h".equals(arg) || "--help".equals(arg)) {
                    showHelp = true;
                } else if ("-r".equals(arg) || "--recursive".equals(arg)) {
                    recursive = true;
                } else if ("-f".equals(arg) || "--overwrite".equals(arg)) {
                    overwrite = true;
                } else if ("-s".equals(arg) || "--skip-existing".equals(arg)) {
                    skipExisting = true;
                } else if ("-F".equals(arg) || "--format".equals(arg)) {
                    formatSpec = requireValue(args, ++i, arg);
                } else if (arg.startsWith("--format=")) {
                    formatSpec = arg.substring("--format=".length());
                } else if ("-o".equals(arg) || "--out".equals(arg)) {
                    outputDir = Path.of(requireValue(args, ++i, arg));
                } else if (arg.startsWith("--out=")) {
                    outputDir = Path.of(arg.substring("--out=".length()));
                } else if ("--ayanamsa".equals(arg)) {
                    ayanamsa = parseAyanamsa(requireValue(args, ++i, arg));
                } else if (arg.startsWith("--ayanamsa=")) {
                    ayanamsa = parseAyanamsa(arg.substring("--ayanamsa=".length()));
                } else if ("--rahu-node".equals(arg)) {
                    rahuNode = parseRahuNode(requireValue(args, ++i, arg));
                } else if (arg.startsWith("--rahu-node=")) {
                    rahuNode = parseRahuNode(arg.substring("--rahu-node=".length()));
                } else if ("--log-level".equals(arg)) {
                    logLevel = parseLogLevel(requireValue(args, ++i, arg));
                } else if (arg.startsWith("--log-level=")) {
                    logLevel = parseLogLevel(arg.substring("--log-level=".length()));
                } else if (arg.startsWith("-")) {
                    err.println("Error: Unknown option: " + arg);
                    printUsage(err);
                    return EXIT_INVALID_ARGS;
                } else {
                    inputs.add(Path.of(arg));
                }
            }
        } catch (IllegalArgumentException e) {
            err.println("Error: " + e.getMessage());
            printUsage(err);
            return EXIT_INVALID_ARGS;
        }

        if (showHelp) {
            printUsage(out);
            return EXIT_OK;
        }

        if (overwrite && skipExisting) {
            err.println("Error: --overwrite and --skip-existing cannot be used together.");
            return EXIT_INVALID_ARGS;
        }

        boolean exportMd = false;
        boolean exportXml = false;
        boolean exportPdf = false;
        if (formatSpec == null || formatSpec.trim().isEmpty()) {
            err.println("Error: --format requires at least one format (md, xml, pdf, all).");
            return EXIT_INVALID_ARGS;
        }
        for (String token : formatSpec.split(",")) {
            String f = token.trim().toLowerCase(Locale.ROOT);
            if (f.isEmpty()) {
                continue;
            }
            switch (f) {
                case "md":
                    exportMd = true;
                    break;
                case "xml":
                    exportXml = true;
                    break;
                case "pdf":
                    exportPdf = true;
                    break;
                case "all":
                    exportMd = true;
                    exportXml = true;
                    exportPdf = true;
                    break;
                default:
                    err.println("Error: Unsupported format '" + token.trim() + "'. Allowed: md, xml, pdf, all.");
                    return EXIT_INVALID_ARGS;
            }
        }
        if (!exportMd && !exportXml && !exportPdf) {
            err.println("Error: --format requires at least one format (md, xml, pdf, all).");
            return EXIT_INVALID_ARGS;
        }

        if (inputs.isEmpty()) {
            err.println("Error: At least one input .ash file or directory must be specified.");
            printUsage(err);
            return EXIT_INVALID_ARGS;
        }

        for (Path input : inputs) {
            if (!Files.exists(input)) {
                err.println("Error: Input path does not exist: " + input);
                return EXIT_INVALID_ARGS;
            }
            if (!Files.isDirectory(input) && !BatchHoroscopeExporter.isAshFile(input)) {
                err.println("Error: Input file must have .ash extension: " + input);
                return EXIT_INVALID_ARGS;
            }
        }

        if (outputDir != null && Files.exists(outputDir) && !Files.isDirectory(outputDir)) {
            err.println("Error: Output path exists and is not a directory: " + outputDir);
            return EXIT_INVALID_ARGS;
        }

        OverwriteMode initialMode;
        if (overwrite) {
            initialMode = OverwriteMode.YES_TO_ALL;
        } else if (skipExisting || !interactive) {
            initialMode = OverwriteMode.NO_TO_ALL;
        } else {
            initialMode = OverwriteMode.PROMPT;
        }

        BatchExportConfig config = new BatchExportConfig(
                inputs, outputDir, recursive, exportMd, exportXml, exportPdf, initialMode, ayanamsa, rahuNode
        );

        ConflictResolver resolver = interactive ? createInteractiveResolver(in, out) : (stem, existing) -> ConflictDecision.NO_TO_ALL;

        applyLogLevel(logLevel);

        try {
            BatchHoroscopeExporter exporter = new BatchHoroscopeExporter();
            BatchExportSummary summary = exporter.export(config, resolver, out, err);
            return (summary.failed() > 0) ? EXIT_PARTIAL_FAILURE : EXIT_OK;
        } catch (OutputCollisionException e) {
            err.println("Error: " + e.getMessage());
            return EXIT_INVALID_ARGS;
        }
    }

    private static ConflictResolver createInteractiveResolver(BufferedReader in, PrintStream out) {
        return (stem, existingFiles) -> {
            StringBuilder names = new StringBuilder();
            for (int i = 0; i < existingFiles.size(); i++) {
                if (i > 0) names.append(", ");
                names.append(existingFiles.get(i).getFileName());
            }
            while (true) {
                out.print("Output already exists for " + stem + " (" + names + "). Overwrite? [y/n/[na]/ya]: ");
                out.flush();
                String line;
                try {
                    line = (in != null) ? in.readLine() : null;
                } catch (IOException e) {
                    return ConflictDecision.NO_TO_ALL;
                }
                if (line == null) {
                    return ConflictDecision.NO_TO_ALL;
                }
                String choice = line.trim().toLowerCase(Locale.ROOT);
                if (choice.isEmpty() || "na".equals(choice)) {
                    return ConflictDecision.NO_TO_ALL;
                } else if ("n".equals(choice)) {
                    return ConflictDecision.NO;
                } else if ("y".equals(choice)) {
                    return ConflictDecision.YES;
                } else if ("ya".equals(choice)) {
                    return ConflictDecision.YES_TO_ALL;
                } else {
                    out.println("Invalid choice. Enter y (yes), n (no), na (no to all, default), or ya (yes to all).");
                }
            }
        };
    }

    private static String requireValue(String[] args, int index, String flag) {
        if (index >= args.length) {
            throw new IllegalArgumentException("Missing value for option: " + flag);
        }
        return args[index];
    }

    private static Ayanamsa parseAyanamsa(String val) {
        String normalized = val.trim().toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "lahiri":
            case "lahari":
                return Ayanamsa.LAHARI;
            case "raman":
                return Ayanamsa.RAMAN;
            case "kp":
            case "krishnamurthi":
                return Ayanamsa.KRISHNAMURTHI;
            default:
                throw new IllegalArgumentException("Invalid ayanamsa '" + val + "'. Allowed: lahiri, raman, kp.");
        }
    }

    private static RahuNode parseRahuNode(String val) {
        String normalized = val.trim().toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "mean":
                return RahuNode.MEAN;
            case "true":
                return RahuNode.TRUE;
            default:
                throw new IllegalArgumentException("Invalid rahu-node '" + val + "'. Allowed: mean, true.");
        }
    }

    private static Level parseLogLevel(String val) {
        String normalized = val.trim().toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "off":
                return Level.OFF;
            case "severe":
                return Level.SEVERE;
            case "warning":
                return Level.WARNING;
            case "info":
                return Level.INFO;
            case "fine":
                return Level.FINE;
            default:
                throw new IllegalArgumentException("Invalid log-level '" + val + "'. Allowed: off, severe, warning, info, fine.");
        }
    }

    private static void applyLogLevel(Level level) {
        Logger.getLogger("org.apache.fop").setLevel(level);
        Logger.getLogger("app.astrosoft").setLevel(level);
        if (level.intValue() < Level.INFO.intValue()) {
            Logger root = Logger.getLogger("");
            for (Handler h : root.getHandlers()) {
                if (h.getLevel().intValue() > level.intValue()) {
                    h.setLevel(level);
                }
            }
        }
    }

    public static void printUsage(PrintStream ps) {
        ps.println("Usage: java -jar bin/AstroSoft.jar --batch [OPTIONS] <input_path...>");
        ps.println();
        ps.println("Options:");
        ps.println("  --batch                    Run headless batch horoscope export");
        ps.println("  -F, --format <list>        Comma-separated formats: md, xml, pdf, all (default: md)");
        ps.println("  -o, --out <dir>            Output directory (default: side-by-side with each .ash file)");
        ps.println("  -r, --recursive            Recursively scan input directories for .ash files");
        ps.println("  -f, --overwrite            Overwrite all existing output files without prompting");
        ps.println("  -s, --skip-existing        Skip all existing output files without prompting");
        ps.println("      --ayanamsa <name>      Override Ayanamsa: lahiri, raman, kp (default: lahiri)");
        ps.println("      --rahu-node <mode>     Override Rahu/Ketu node: mean, true (default: mean)");
        ps.println("      --log-level <level>    Log severity: off, severe, warning, info, fine (default: severe)");
        ps.println("  -h, --help                 Show this help message and exit");
    }
}
