/**
 * TransitTableGenerator.java
 *
 * Headless utility to compute contiguous, non-overlapping planetary transit tables
 * using Swiss Ephemeris sidereal Lahiri calculations across 1800-2200 (400 years).
 *
 * Supports Saturn, Jupiter, and Rahu (Mean Node).
 * Outputs canonical CSV format matching jyotish-db planet_transits table schema.
 *
 * @author Astrosoft Team
 */
package app.astrosoft.export;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import swisseph.SweConst;
import swisseph.SweDate;
import swisseph.SwissEph;
import swisseph.TCPlanet;

public class TransitTableGenerator {

    private static final Logger log = Logger.getLogger(TransitTableGenerator.class.getName());

    public static final String CSV_HEADER = "planet,ayanamsa,rasi_num,rasi,start_date,end_date,is_retrograde_reentry";

    public static final String[] RASI_NAMES = {
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    };

    public static class TransitRow {
        private final String planet;
        private final String ayanamsa;
        private final int rasiNum;
        private final String rasi;
        private final LocalDate startDate;
        private final LocalDate endDate;
        private final boolean isRetrogradeReentry;

        public TransitRow(String planet, String ayanamsa, int rasiNum, String rasi,
                          LocalDate startDate, LocalDate endDate, boolean isRetrogradeReentry) {
            this.planet = planet;
            this.ayanamsa = ayanamsa;
            this.rasiNum = rasiNum;
            this.rasi = rasi;
            this.startDate = startDate;
            this.endDate = endDate;
            this.isRetrogradeReentry = isRetrogradeReentry;
        }

        public String getPlanet() { return planet; }
        public String getAyanamsa() { return ayanamsa; }
        public int getRasiNum() { return rasiNum; }
        public String getRasi() { return rasi; }
        public LocalDate getStartDate() { return startDate; }
        public LocalDate getEndDate() { return endDate; }
        public boolean isRetrogradeReentry() { return isRetrogradeReentry; }

        public String toCsvLine() {
            return String.format("%s,%s,%d,%s,%s,%s,%b",
                planet, ayanamsa, rasiNum, rasi, startDate, endDate, isRetrogradeReentry);
        }
    }

    private final SwissEph sw;
    private final int transitFlag;

    public TransitTableGenerator() {
        this.sw = new SwissEph();
        this.sw.swe_set_sid_mode(SweConst.SE_SIDM_LAHIRI, 0.0, 0.0);
        this.transitFlag = SweConst.SEFLG_TRANSIT_LONGITUDE | SweConst.SEFLG_SIDEREAL;
    }

    /**
     * Computes contiguous transit intervals for a planet between [startDate, endDate) using IST (+5:30) date boundaries.
     */
    public List<TransitRow> computeTransits(int swissPlanetNo, String planetName, boolean isMeanNodeRahu,
                                           LocalDate globalStart, LocalDate globalEnd) {
        List<TransitRow> rows = new ArrayList<>();

        double curJD = new SweDate(globalStart.getYear(), globalStart.getMonthValue(), globalStart.getDayOfMonth(), 0.0).getJulDay();
        double endJD = new SweDate(globalEnd.getYear(), globalEnd.getMonthValue(), globalEnd.getDayOfMonth(), 0.0).getJulDay();

        TCPlanet[] tcs = new TCPlanet[12];
        for (int i = 0; i < 12; i++) {
            tcs[i] = new TCPlanet(sw, swissPlanetNo, transitFlag, i * 30.0);
        }

        double t = curJD;
        LocalDate curStart = globalStart;
        int prevRasi = -1;

        while (t < endJD) {
            double[] r = new double[6];
            sw.swe_calc_ut(t, swissPlanetNo, SweConst.SEFLG_SWIEPH | SweConst.SEFLG_SPEED | SweConst.SEFLG_SIDEREAL, r, new StringBuffer());
            double lon = ((r[0] % 360.0) + 360.0) % 360.0;
            int rasi = ((int)(lon / 30.0)) + 1; // 1..12

            double nextT;
            if (isMeanNodeRahu) {
                int bwdIdx = (rasi - 1) % 12;
                nextT = sw.getTransitUT(tcs[bwdIdx], t + 0.001, false);
            } else {
                int fwdIdx = rasi % 12;
                int bwdIdx = (rasi - 1) % 12;
                double tFwd = sw.getTransitUT(tcs[fwdIdx], t + 0.001, false);
                double tBwd = sw.getTransitUT(tcs[bwdIdx], t + 0.001, false);
                nextT = Math.min(tFwd, tBwd);
            }

            if (nextT >= endJD) {
                boolean isRetro = (!isMeanNodeRahu && prevRasi != -1 && (rasi - prevRasi + 12) % 12 == 11);
                rows.add(new TransitRow(planetName, "Lahiri", rasi, RASI_NAMES[rasi - 1], curStart, globalEnd, isRetro));
                break;
            }

            // Convert ingress UT Julian Day to IST (+5:30) date
            SweDate sd = new SweDate(nextT + (5.5 / 24.0));
            LocalDate nextDate = LocalDate.of(sd.getYear(), sd.getMonth(), sd.getDay());

            if (nextDate.isAfter(curStart)) {
                boolean isRetro = (!isMeanNodeRahu && prevRasi != -1 && (rasi - prevRasi + 12) % 12 == 11);
                rows.add(new TransitRow(planetName, "Lahiri", rasi, RASI_NAMES[rasi - 1], curStart, nextDate, isRetro));

                prevRasi = rasi;
                curStart = nextDate;
            } else {
                prevRasi = rasi;
            }

            t = nextT + 0.01; // advance ~15 mins into the new sign
        }

        validateRows(rows, planetName, globalStart, globalEnd);
        return rows;
    }

    private void validateRows(List<TransitRow> rows, String planetName, LocalDate expectedStart, LocalDate expectedEnd) {
        if (rows.isEmpty()) {
            throw new IllegalStateException("No transit rows computed for " + planetName);
        }
        if (!rows.get(0).getStartDate().equals(expectedStart)) {
            throw new IllegalStateException(planetName + " initial start date " + rows.get(0).getStartDate() + " != " + expectedStart);
        }
        if (!rows.get(rows.size() - 1).getEndDate().equals(expectedEnd)) {
            throw new IllegalStateException(planetName + " final end date " + rows.get(rows.size() - 1).getEndDate() + " != " + expectedEnd);
        }
        for (int i = 0; i < rows.size(); i++) {
            TransitRow row = rows.get(i);
            if (!row.getStartDate().isBefore(row.getEndDate())) {
                throw new IllegalStateException("Non-positive interval at row " + i + ": " + row.toCsvLine());
            }
            if (i > 0) {
                TransitRow prev = rows.get(i - 1);
                if (!prev.getEndDate().equals(row.getStartDate())) {
                    throw new IllegalStateException("Gap/overlap between row " + (i - 1) + " and " + i + ": " +
                        prev.getEndDate() + " vs " + row.getStartDate());
                }
            }
        }
    }

    public static void writeCsv(File targetFile, List<TransitRow> rows) throws IOException {
        targetFile.getParentFile().mkdirs();
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(targetFile))) {
            bw.write(CSV_HEADER);
            bw.newLine();
            for (TransitRow row : rows) {
                bw.write(row.toCsvLine());
                bw.newLine();
            }
        }
    }

    public static void main(String[] args) {
        String targetDir = (args.length > 0) ? args[0] : "seeds";
        File dir = new File(targetDir);

        LocalDate start = LocalDate.of(1800, 1, 1);
        LocalDate end = LocalDate.of(2201, 1, 1);

        TransitTableGenerator gen = new TransitTableGenerator();

        System.out.printf("Generating transits for 1800-2200 into directory: %s%n", dir.getAbsolutePath());

        long t0 = System.currentTimeMillis();

        List<TransitRow> saturnRows = gen.computeTransits(SweConst.SE_SATURN, "Saturn", false, start, end);
        System.out.printf("  Saturn: %d rows%n", saturnRows.size());

        List<TransitRow> jupiterRows = gen.computeTransits(SweConst.SE_JUPITER, "Jupiter", false, start, end);
        System.out.printf("  Jupiter: %d rows%n", jupiterRows.size());

        List<TransitRow> rahuRows = gen.computeTransits(SweConst.SE_MEAN_NODE, "Rahu", true, start, end);
        System.out.printf("  Rahu (Mean Node): %d rows%n", rahuRows.size());

        List<TransitRow> combinedRows = new ArrayList<>(saturnRows.size() + jupiterRows.size() + rahuRows.size());
        combinedRows.addAll(saturnRows);
        combinedRows.addAll(jupiterRows);
        combinedRows.addAll(rahuRows);

        try {
            File saturnFile = new File(dir, "saturn_transits_lahiri_1800_2200.csv");
            writeCsv(saturnFile, saturnRows);
            System.out.printf("  Wrote %s (%d rows)%n", saturnFile.getName(), saturnRows.size());

            File jupiterFile = new File(dir, "jupiter_transits_lahiri_1800_2200.csv");
            writeCsv(jupiterFile, jupiterRows);
            System.out.printf("  Wrote %s (%d rows)%n", jupiterFile.getName(), jupiterRows.size());

            File rahuFile = new File(dir, "rahu_transits_lahiri_1800_2200.csv");
            writeCsv(rahuFile, rahuRows);
            System.out.printf("  Wrote %s (%d rows)%n", rahuFile.getName(), rahuRows.size());

            File combinedFile = new File(dir, "planet_transits_lahiri_1800_2200.csv");
            writeCsv(combinedFile, combinedRows);
            System.out.printf("  Wrote %s (%d rows)%n", combinedFile.getName(), combinedRows.size());

            long dt = System.currentTimeMillis() - t0;
            System.out.printf("Done in %d ms! Total transit intervals: %d%n", dt, combinedRows.size());
        } catch (IOException e) {
            System.err.println("Failed to write CSV files: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
