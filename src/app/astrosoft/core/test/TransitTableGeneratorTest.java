package app.astrosoft.core.test;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import junit.framework.TestCase;
import swisseph.SweConst;

import app.astrosoft.export.TransitTableGenerator;
import app.astrosoft.export.TransitTableGenerator.TransitRow;

public class TransitTableGeneratorTest extends TestCase {

    private Path tempDir;
    private TransitTableGenerator generator;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        tempDir = Files.createTempDirectory("astrosoft_transit_test_");
        generator = new TransitTableGenerator();
    }

    @Override
    protected void tearDown() throws Exception {
        if (tempDir != null && Files.exists(tempDir)) {
            try (Stream<Path> walk = Files.walk(tempDir)) {
                walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (Exception ignored) {
                    }
                });
            }
        }
        super.tearDown();
    }

    public void testSaturnTransitsContiguityAndAnchors() {
        LocalDate start = LocalDate.of(2020, 1, 1);
        LocalDate end = LocalDate.of(2030, 1, 1);

        List<TransitRow> rows = generator.computeTransits(SweConst.SE_SATURN, "Saturn", false, start, end);
        assertNotNull(rows);
        assertFalse(rows.isEmpty());

        assertEquals(start, rows.get(0).getStartDate());
        assertEquals(end, rows.get(rows.size() - 1).getEndDate());

        boolean foundAquarius = false;
        boolean foundPisces = false;

        for (int i = 0; i < rows.size(); i++) {
            TransitRow r = rows.get(i);
            assertTrue("Start must be before End: " + r.toCsvLine(), r.getStartDate().isBefore(r.getEndDate()));

            if (i > 0) {
                TransitRow prev = rows.get(i - 1);
                assertEquals("Contiguity broken: " + prev.toCsvLine() + " vs " + r.toCsvLine(),
                    prev.getEndDate(), r.getStartDate());
            }

            if (r.getRasiNum() == 11 && r.getStartDate().toString().equals("2023-01-17") &&
                r.getEndDate().toString().equals("2025-03-29")) {
                foundAquarius = true;
                assertFalse(r.isRetrogradeReentry());
            }

            if (r.getRasiNum() == 12 && r.getStartDate().toString().equals("2025-03-29") &&
                r.getEndDate().toString().equals("2027-06-03")) {
                foundPisces = true;
                assertFalse(r.isRetrogradeReentry());
            }
        }

        assertTrue("Expected Saturn Aquarius 2023-01-17 to 2025-03-29", foundAquarius);
        assertTrue("Expected Saturn Pisces 2025-03-29 to 2027-06-03", foundPisces);
    }

    public void testJupiterTransitsContiguityAndAnchors() {
        LocalDate start = LocalDate.of(2023, 1, 1);
        LocalDate end = LocalDate.of(2026, 1, 1);

        List<TransitRow> rows = generator.computeTransits(SweConst.SE_JUPITER, "Jupiter", false, start, end);
        assertNotNull(rows);
        assertFalse(rows.isEmpty());

        boolean foundTaurus = false;
        for (int i = 0; i < rows.size(); i++) {
            TransitRow r = rows.get(i);
            assertTrue(r.getStartDate().isBefore(r.getEndDate()));
            if (i > 0) {
                assertEquals(rows.get(i - 1).getEndDate(), r.getStartDate());
            }

            if (r.getRasiNum() == 2 && r.getStartDate().toString().equals("2024-05-01") &&
                r.getEndDate().toString().equals("2025-05-14")) {
                foundTaurus = true;
                assertFalse(r.isRetrogradeReentry());
            }
        }

        assertTrue("Expected Jupiter Taurus 2024-05-01 to 2025-05-14", foundTaurus);
    }

    public void testRahuMeanNodeTransitsContiguityAndAnchors() {
        LocalDate start = LocalDate.of(2020, 1, 1);
        LocalDate end = LocalDate.of(2026, 1, 1);

        List<TransitRow> rows = generator.computeTransits(SweConst.SE_MEAN_NODE, "Rahu", true, start, end);
        assertNotNull(rows);
        assertFalse(rows.isEmpty());

        boolean foundPisces = false;
        for (int i = 0; i < rows.size(); i++) {
            TransitRow r = rows.get(i);
            assertTrue(r.getStartDate().isBefore(r.getEndDate()));
            assertFalse("Mean Node Rahu must never be retrograde reentry", r.isRetrogradeReentry());
            if (i > 0) {
                assertEquals(rows.get(i - 1).getEndDate(), r.getStartDate());
            }

            if (r.getRasiNum() == 12 && r.getStartDate().toString().equals("2023-10-30") &&
                r.getEndDate().toString().equals("2025-05-18")) {
                foundPisces = true;
            }
        }

        assertTrue("Expected Rahu Pisces 2023-10-30 to 2025-05-18", foundPisces);
    }

    public void testCsvExport() throws Exception {
        LocalDate start = LocalDate.of(2023, 1, 1);
        LocalDate end = LocalDate.of(2025, 1, 1);

        List<TransitRow> rows = generator.computeTransits(SweConst.SE_SATURN, "Saturn", false, start, end);
        File csvFile = tempDir.resolve("saturn_test.csv").toFile();

        TransitTableGenerator.writeCsv(csvFile, rows);
        assertTrue(csvFile.exists());

        try (BufferedReader br = new BufferedReader(new FileReader(csvFile))) {
            String header = br.readLine();
            assertEquals(TransitTableGenerator.CSV_HEADER, header);

            String firstRow = br.readLine();
            assertNotNull(firstRow);
            assertTrue(firstRow.startsWith("Saturn,Lahiri,"));
        }
    }
}
