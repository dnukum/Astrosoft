package app.astrosoft.core.test;

import java.util.*;
import junit.framework.TestCase;

import app.astrosoft.beans.BalamDateCell;
import app.astrosoft.beans.BalamRowBean;
import app.astrosoft.beans.BalamWindowDetails;
import app.astrosoft.beans.BalamWindowDetails.SubhaHoraSlice;
import app.astrosoft.beans.MuhurtaProfile;
import app.astrosoft.beans.Place;
import app.astrosoft.consts.*;
import app.astrosoft.core.*;
import app.astrosoft.core.MuhurtaWindowsCalculator.Window;
import app.astrosoft.ui.table.MapTableRow;
import app.astrosoft.ui.table.TableData;

/**
 * TDD suite for BalamFilterMode, BalamSliceEvaluator, Baby Events,
 * Rahu/Yama synthetic clipping, effStart ceiling, and non-destructive visibility.
 */
public class BalamCalendarSliceTest extends TestCase {

    private static final Place CHENNAI = new Place(
        "Chennai", "Tamil Nadu", "India",
        new Place.Location(13, 4, Place.Direction.NORTH),
        new Place.Location(80, 17, Place.Direction.EAST),
        "Asia/Kolkata"
    );
    private static final TimeZone IST = CHENNAI.astrosoftTimeZone().getTimeZone();

    private static Date istDate(int year, int month, int day, int hour, int minute, int second, int ms) {
        Calendar c = Calendar.getInstance(IST);
        c.clear();
        c.set(year, month - 1, day, hour, minute, second);
        c.set(Calendar.MILLISECOND, ms);
        return c.getTime();
    }

    public void testAll11EventCategoryStarSetsAndBackupStars() {
        assertEquals(18, BalamFilterMode.BUSINESS_DECISIONS.getAllowedStars().size());
        assertEquals(18, BalamFilterMode.JOB_INTERVIEW.getAllowedStars().size());
        assertEquals(18, BalamFilterMode.FINANCIAL_INVESTMENT.getAllowedStars().size());
        assertEquals(16, BalamFilterMode.LEARNING_NEW_SKILL.getAllowedStars().size());
        assertEquals(15, BalamFilterMode.VEHICLE_PURCHASE.getAllowedStars().size());
        assertEquals(18, BalamFilterMode.TRAVEL.getAllowedStars().size());
        assertEquals(14, BalamFilterMode.MARRIAGE.getAllowedStars().size());
        assertEquals(15, BalamFilterMode.HOUSE_WARMING.getAllowedStars().size());
        assertEquals(14, BalamFilterMode.CONSTRUCTION.getAllowedStars().size());
        assertEquals(13, BalamFilterMode.BABY_SHOWER.getAllowedStars().size());
        assertEquals(14, BalamFilterMode.EAR_PIERCING.getAllowedStars().size());

        // Defensive copy check
        EnumSet<Nakshathra> copy = BalamFilterMode.BUSINESS_DECISIONS.getAllowedStars();
        copy.clear();
        assertEquals(18, BalamFilterMode.BUSINESS_DECISIONS.getAllowedStars().size());

        // Vehicle Purchase aligned with 2021/2026 decks: Avittam included, Thiruvonam excluded
        assertTrue(BalamFilterMode.VEHICLE_PURCHASE.getAllowedStars().contains(Nakshathra.Avittam));
        assertFalse(BalamFilterMode.VEHICLE_PURCHASE.getAllowedStars().contains(Nakshathra.Thiruvonam));
    }

    public void testPersonalBalamTara3ThirdParyayaAndTwoPersonSemantics() {
        // Ashwini -> Kettai = 18th star => Tara = 9 (Paryaya 2)
        // Ashwini -> Punarpoosam = 7th star => Tara = 7 (Paryaya 1)
        // Ashwini -> Bharani = 2nd star, Ashwini -> Krithika = 3rd star (Tara 3, Paryaya 1 -> rejected)
        // Ashwini -> Uththiram = 12th star (Tara 3, Paryaya 2 -> rejected)
        // Ashwini -> Uththiradam = 21st star (Tara 3, Paryaya 3 -> conditional PASS for Event Categories)
        MuhurtaProfile p1 = new MuhurtaProfile("P1", Rasi.Mesha, Nakshathra.Ashwini);
        MuhurtaProfile p2 = new MuhurtaProfile("P2", Rasi.Vrishabha, Nakshathra.Rohini);

        Date s = istDate(2026, 10, 15, 6, 0, 0, 0);
        Date e = istDate(2026, 10, 15, 18, 0, 0, 0);

        // Uththiram (Tara 3, Paryaya 2 for P1) -> fails for P1
        BalamRowBean rowUththiram = new BalamRowBean(s, e, Nakshathra.Uththiram, Rasi.Kanya);
        assertFalse(BalamSliceEvaluator.isRowBalamAndStarSuitable(rowUththiram, p1, null, BalamFilterMode.BUSINESS_DECISIONS));

        // Uththiradam (Tara 3, Paryaya 3 for P1) -> PASSES for Event Categories
        BalamRowBean rowUththiradam = new BalamRowBean(s, e, Nakshathra.Uththiradam, Rasi.Makara);
        assertTrue(BalamSliceEvaluator.isRowBalamAndStarSuitable(rowUththiradam, p1, null, BalamFilterMode.BUSINESS_DECISIONS));

        // Magam: P1 (Tara 1, Chandra 5) passes; P2 (Tara 7, Chandra 4) fails
        BalamRowBean rowMagam = new BalamRowBean(s, e, Nakshathra.Magam, Rasi.Simha);
        assertFalse("PERSONAL_BALAM uses AND semantics",
            BalamSliceEvaluator.isRowBalamAndStarSuitable(rowMagam, p1, p2, BalamFilterMode.PERSONAL_BALAM));
        assertTrue("Event Categories use OR semantics",
            BalamSliceEvaluator.isRowBalamAndStarSuitable(rowMagam, p1, p2, BalamFilterMode.BUSINESS_DECISIONS));
    }

    public void testBabyEventsBeforeNoonAndShuklaPaksha() {
        // 2026-10-16 is Friday; Punarpoosam is in BABY_SHOWER and has Siddha on Friday!
        Date rowStart = istDate(2026, 10, 16, 0, 0, 0, 0);
        Date rowEnd = istDate(2026, 10, 16, 20, 0, 0, 0);
        BalamRowBean row = new BalamRowBean(rowStart, rowEnd, Nakshathra.Punarpoosam, Rasi.Mithuna);

        long h02 = istDate(2026, 10, 16, 2, 0, 0, 0).getTime();
        long h04 = istDate(2026, 10, 16, 4, 0, 0, 0).getTime();
        long h11 = istDate(2026, 10, 16, 11, 0, 0, 0).getTime();
        long h13 = istDate(2026, 10, 16, 13, 0, 0, 0).getTime();

        List<Window> horas = Arrays.asList(
            Window.synthetic("Subha Hora", h02, h04, false, false, false),
            Window.synthetic("Subha Hora", h11, h13, false, false, false)
        );
        // Fixed Shukla Panchami, Friday (Solar Vara)
        SunriseVara fixedRise = new SunriseVara(IST, d -> {
            d.set(Calendar.HOUR_OF_DAY, 6);
            return d.getTimeInMillis();
        });
        // Sun=33, Moon=85 => phase=52 deg (Shukla Panchami); Moon=85 => Punarpoosam (80..93.33)
        List<PanchangaWindowEngine.Segment> segs = PanchangaWindowEngine.generate(
            rowStart, rowEnd, IST, t -> new double[]{33.0, 85.0}, fixedRise);

        List<SubhaHoraSlice> slices = BalamSliceEvaluator.evaluateSlices(
            horas, Collections.emptyList(), segs, row, IST, fixedRise, null, null, BalamFilterMode.BABY_SHOWER);

        assertEquals("Pre-sunrise + morning + afternoon = 3 slices", 3, slices.size());
        assertFalse("02:00-04:00 AM pre-sunrise must fail", slices.get(0).isSuitable());
        assertTrue(slices.get(0).getReasons().contains("After Noon"));
        assertTrue("11:00-12:00 PM must pass", slices.get(1).isSuitable());
        assertFalse("12:00-01:00 PM must fail", slices.get(2).isSuitable());
        assertTrue(slices.get(2).getReasons().contains("After Noon"));
    }

    public void testSyntheticRahuYamaNoArtificialKaranaSplitsAndEffStartCeiling() {
        // Friday, Ashwini (Amirtha), Shukla Panchami
        Date rowStart = istDate(2026, 10, 16, 7, 0, 0, 450); // non-zero ms!
        Date rowEnd = istDate(2026, 10, 16, 12, 0, 0, 0);
        BalamRowBean row = new BalamRowBean(rowStart, rowEnd, Nakshathra.Ashwini, Rasi.Mesha);

        long hStart = istDate(2026, 10, 16, 7, 0, 0, 450).getTime();
        long hEnd = istDate(2026, 10, 16, 10, 0, 0, 0).getTime();
        long rahuStart = istDate(2026, 10, 16, 8, 30, 0, 0).getTime();
        long rahuEnd = istDate(2026, 10, 16, 9, 0, 0, 0).getTime();

        List<Window> horas = Collections.singletonList(Window.synthetic("Subha Hora", hStart, hEnd, false, false, true));
        List<Window> rahu = Collections.singletonList(Window.synthetic("Rahu Kala", rahuStart, rahuEnd, false, false, false));

        SunriseVara fixedRise = new SunriseVara(IST, d -> {
            d.set(Calendar.HOUR_OF_DAY, 6);
            return d.getTimeInMillis();
        });
        // Karana changes at 07:45 (phase moves from 52 deg to 55 deg inside Shukla Panchami 48..60!)
        long karanaSwitch = istDate(2026, 10, 16, 7, 45, 0, 0).getTime();
        List<PanchangaWindowEngine.Segment> segs = PanchangaWindowEngine.generate(
            rowStart, rowEnd, IST, t -> new double[]{310.0, t < karanaSwitch ? 2.0 : 5.0}, fixedRise);

        List<SubhaHoraSlice> slices = BalamSliceEvaluator.evaluateSlices(
            horas, rahu, segs, row, IST, fixedRise, null, null, BalamFilterMode.BUSINESS_DECISIONS);

        // Must be 3 slices: [07:00:01..08:30] PASS (merged across Karana!), [08:30..09:00] Rahu Kala, [09:00..10:00] PASS
        assertEquals(3, slices.size());
        assertTrue(slices.get(0).isSuitable());
        assertTrue("partial flag preserved", slices.get(0).isPartial());
        assertEquals("effStart ceiled to whole second",
            istDate(2026, 10, 16, 7, 0, 1, 0).getTime(), slices.get(0).getStart());
        assertTrue("Karana transition merged into display",
            slices.get(0).getKaranaDisplay().contains("\u2192"));
        assertFalse(slices.get(1).isSuitable());
        assertEquals(Collections.singletonList("Rahu Kala"), slices.get(1).getReasons());
        assertTrue(slices.get(2).isSuitable());
    }

    public void testNonDestructiveDefaultVisibilityVsHideZeroRowsAndDetails() {
        Date refDate = istDate(2026, 10, 15, 10, 0, 0, 0);
        MuhurtaProfile p1 = new MuhurtaProfile("P1", Rasi.Mesha, Nakshathra.Ashwini);
        MyMuhurta muhurta = new MyMuhurta(refDate, refDate, CHENNAI, p1);

        TableData<MapTableRow> allRows = muhurta.getBalamCalendarTable(2026, 10, null, BalamFilterMode.BUSINESS_DECISIONS, false);
        TableData<MapTableRow> hiddenRows = muhurta.getBalamCalendarTable(2026, 10, null, BalamFilterMode.BUSINESS_DECISIONS, true);

        assertEquals("Unchecked Hide 0-match rows keeps all 42 rows", 42, allRows.getRowCount());
        assertTrue("Checked Hide 0-match rows filters down", hiddenRows.getRowCount() > 0 && hiddenRows.getRowCount() < 42);

        BalamDateCell firstCell = (BalamDateCell) allRows.getRow(0).getColumnData(AstrosoftTableColumn.Date);
        assertNotNull("Date cell carries suitability badge in event mode", firstCell.getSuitable());

        BalamDateCell firstHiddenCell = (BalamDateCell) hiddenRows.getRow(0).getColumnData(AstrosoftTableColumn.Date);
        assertEquals(Boolean.TRUE, firstHiddenCell.getSuitable());

        BalamWindowDetails details = muhurta.getBalamWindowDetails(
            firstHiddenCell.getRow(), null, EnumSet.noneOf(Nakshathra.class), BalamFilterMode.BUSINESS_DECISIONS);
        assertFalse(details.getSubhaHoraSlices().isEmpty());
    }

    public void testBalamWindowDetailsIncludesRahuYamaAbhijitAndBrahmaWindows() {
        Calendar start = Calendar.getInstance(Place.getDefault().astrosoftTimeZone().getTimeZone());
        start.set(2026, Calendar.DECEMBER, 6, 0, 0, 0);
        start.set(Calendar.MILLISECOND, 0);
        Calendar end = (Calendar) start.clone();
        end.add(Calendar.DAY_OF_MONTH, 1);
        MyMuhurta muhurta = new MyMuhurta(start.getTime(), start.getTime(), Place.getDefault());

        BalamWindowDetails details = muhurta.getBalamWindowDetails(
            start.getTime(), end.getTime(), EnumSet.noneOf(Nakshathra.class), BalamFilterMode.NONE);

        boolean hasRahu = false, hasYama = false, hasAbhijit = false, hasBrahma = false;
        for (MuhurtaWindowsCalculator.Window w : details.getRahuYamaWindows()) {
            if ("Rahu Kala".equals(w.kind)) hasRahu = true;
            if ("Yama Kanda".equals(w.kind)) hasYama = true;
        }
        for (MuhurtaWindowsCalculator.Window w : details.getTimingWindows()) {
            if ("Abhijit Muhurta".equals(w.kind)) hasAbhijit = true;
            if ("Brahma Muhurta".equals(w.kind)) hasBrahma = true;
        }
        assertTrue("Expected Rahu Kala in rahuYamaWindows", hasRahu);
        assertTrue("Expected Yama Kanda in rahuYamaWindows", hasYama);
        assertTrue("Expected Abhijit Muhurta in timingWindows", hasAbhijit);
        assertTrue("Expected Brahma Muhurta in timingWindows", hasBrahma);
    }

    public void testSubhaHoraSliceIncludesHoraLordAndTransitions() {
        TimeZone tz = TimeZone.getTimeZone("UTC");
        Calendar day = Calendar.getInstance(tz);
        day.set(2026, Calendar.DECEMBER, 6, 0, 0, 0); // Sunday
        day.set(Calendar.MILLISECOND, 0);

        SunriseVara fixedSunrise = new SunriseVara(tz, d -> {
            Calendar r = (Calendar) d.clone();
            r.set(Calendar.HOUR_OF_DAY, 6);
            r.set(Calendar.MINUTE, 0);
            r.set(Calendar.SECOND, 0);
            r.set(Calendar.MILLISECOND, 0);
            return r.getTimeInMillis();
        });

        long t0615 = day.getTimeInMillis() + 6L * 3600_000L + 15L * 60_000L;
        long t0645 = day.getTimeInMillis() + 6L * 3600_000L + 45L * 60_000L;
        long t0630 = day.getTimeInMillis() + 6L * 3600_000L + 30L * 60_000L;
        long t0730 = day.getTimeInMillis() + 7L * 3600_000L + 30L * 60_000L;

        assertEquals("Sun",
            BalamSliceEvaluator.buildHoraLordDisplay(t0615, t0645, tz, fixedSunrise, null, null));
        assertEquals("Sun \u2192 (07:00 AM) Venus",
            BalamSliceEvaluator.buildHoraLordDisplay(t0630, t0730, tz, fixedSunrise, null, null));

        Calendar end = (Calendar) day.clone();
        end.add(Calendar.DAY_OF_MONTH, 1);
        MyMuhurta muhurta = new MyMuhurta(day.getTime(), day.getTime(), Place.getDefault());
        BalamWindowDetails details = muhurta.getBalamWindowDetails(
            day.getTime(), end.getTime(), EnumSet.noneOf(Nakshathra.class), BalamFilterMode.NONE);
        assertFalse(details.getSubhaHoraSlices().isEmpty());
        for (SubhaHoraSlice s : details.getSubhaHoraSlices()) {
            assertFalse("Hora lord must be populated on every SubhaHoraSlice",
                s.getHoraLordDisplay().isEmpty());
        }
    }
}
