package app.astrosoft.core.test;

import java.awt.Point;
import java.util.Calendar;
import java.util.EnumSet;

import junit.framework.TestCase;
import app.astrosoft.beans.BirthData;
import app.astrosoft.beans.Place;
import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Sex;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.ShadBala;
import app.astrosoft.core.ShadBala.Bala;
import app.astrosoft.test.SampleHoroscopes;
import app.astrosoft.ui.view.ShadBalaBarView;
import app.astrosoft.ui.view.ShadBalaView;

/**
 * Verification test suite for Universal Era Shadbala calculations.
 * Validates pre-1900 (1800s, 1600s) charts and ensures zero regression
 * on post-1900 reference charts.
 */
public class ShadBalaUniversalEraTest extends TestCase {

    private Horoscope createHoroscope(int year, int month, int date, int hour, int min, double latitude, double longitude, double timezone) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, month);
        cal.set(Calendar.DATE, date);
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, min);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        Place place = new Place("TestPlace", latitude, longitude, timezone);
        BirthData bd = new BirthData("sample_universal_era_" + year, Sex.Male, cal, place);
        return new Horoscope(bd);
    }

    public void testPre1900Chart1869() {
        // Oct 2, 1869 at 07:12 AM (Porbandar, India: Lat 21.63 N, Long 69.60 E)
        Horoscope h = createHoroscope(1869, Calendar.OCTOBER, 2, 7, 12, 21.63, 69.60, 5.5);
        ShadBala sb = h.getShadBala();
        assertNotNull("ShadBala must be computed for 1869", sb);

        for (Planet p : EnumSet.range(Planet.Sun, Planet.Saturn)) {
            double rupas = sb.getRupa(p);
            double totalBala = sb.getShadBala(p);
            double chesta = sb.getPlanetBala(Bala.ChestaBala, p);
            int rank = sb.getShadBalaRank(p);

            assertTrue("Rupas for " + p + " must be positive", rupas > 0.0);
            assertTrue("Total bala for " + p + " must be positive", totalBala > 0.0);
            assertTrue("Chesta bala for " + p + " must be >= 0", chesta >= 0.0);
            assertTrue("Chesta bala for " + p + " must be <= 60.0", chesta <= 60.0);
            assertTrue("Rank for " + p + " must be between 1 and 7", rank >= 1 && rank <= 7);
        }

        // Check Kala Bala components
        double varaBalaSum = 0;
        double abdaBalaSum = 0;
        double masaBalaSum = 0;
        for (Planet p : EnumSet.range(Planet.Sun, Planet.Saturn)) {
            varaBalaSum += sb.getPlanetBala(Bala.VaraBala, p);
            abdaBalaSum += sb.getPlanetBala(Bala.AbdaBala, p);
            masaBalaSum += sb.getPlanetBala(Bala.MasaBala, p);
        }
        assertEquals("Exactly one planet receives 45 virupas for Vara Bala", 45.0, varaBalaSum, 0.001);
        assertEquals("Exactly one planet receives 15 virupas for Abda Bala", 15.0, abdaBalaSum, 0.001);
        assertEquals("Exactly one planet receives 30 virupas for Masa Bala", 30.0, masaBalaSum, 0.001);
    }

    public void testPre1900BoundaryChart1899() {
        // Dec 31, 1899 at 11:30 PM (Erode: Lat 11.22 N, Long 77.44 E)
        Horoscope h = createHoroscope(1899, Calendar.DECEMBER, 31, 23, 30, 11.22, 77.44, 5.5);
        ShadBala sb = h.getShadBala();
        assertNotNull("ShadBala must be computed for Dec 31, 1899", sb);

        for (Planet p : EnumSet.range(Planet.Sun, Planet.Saturn)) {
            assertTrue("Rupas for " + p + " must be positive", sb.getRupa(p) > 0.0);
            double chesta = sb.getPlanetBala(Bala.ChestaBala, p);
            assertTrue("Chesta bala for " + p + " must be >= 0", chesta >= 0.0);
            assertTrue("Chesta bala for " + p + " must be <= 60.0", chesta <= 60.0);
        }
    }

    public void testPre1827NegativeAharganaChart1800() {
        // Jan 1, 1800 (Mumbai: Lat 18.55 N, Long 72.54 E)
        Horoscope h = createHoroscope(1800, Calendar.JANUARY, 1, 12, 0, 18.55, 72.54, 5.5);
        ShadBala sb = h.getShadBala();
        assertNotNull("ShadBala must be computed for 1800", sb);

        for (Planet p : EnumSet.range(Planet.Sun, Planet.Saturn)) {
            assertTrue("Rupas for " + p + " must be positive", sb.getRupa(p) > 0.0);
            double chesta = sb.getPlanetBala(Bala.ChestaBala, p);
            assertTrue("Chesta bala for " + p + " must be >= 0", chesta >= 0.0);
            assertTrue("Chesta bala for " + p + " must be <= 60.0", chesta <= 60.0);
        }

        // Vara Lord must be Wednesday (Planet.Mercury) for 1800-01-01
        assertEquals("Vara Bala on 1800-01-01 must be awarded to Mercury", 45.0, sb.getPlanetBala(Bala.VaraBala, Planet.Mercury), 0.001);
    }

    public void testDeepHistoricalChart1630() {
        // Feb 19, 1630 at 18:26 (Lat 18.53 N, Long 73.88 E)
        Horoscope h = createHoroscope(1630, Calendar.FEBRUARY, 19, 18, 26, 18.53, 73.88, 5.5);
        ShadBala sb = h.getShadBala();
        assertNotNull("ShadBala must be computed for 1630", sb);

        for (Planet p : EnumSet.range(Planet.Sun, Planet.Saturn)) {
            assertTrue("Rupas for " + p + " must be positive", sb.getRupa(p) > 0.0);
            double chesta = sb.getPlanetBala(Bala.ChestaBala, p);
            assertTrue("Chesta bala for " + p + " must be >= 0", chesta >= 0.0);
            assertTrue("Chesta bala for " + p + " must be <= 60.0", chesta <= 60.0);
        }
    }

    public void testPost1900BaselineSampleChart1() throws Exception {
        // Sample Chart 1 (Dec 11, 1980)
        Horoscope h = SampleHoroscopes.getHoroscope("tests/charts/sample_chart_1.ash");
        ShadBala sb = h.getShadBala();
        assertNotNull("ShadBala must be non-null for Sample Chart 1", sb);

        assertEquals("Sun Rupa", 5.5762, sb.getRupa(Planet.Sun), 0.001);
        assertEquals("Moon Rupa", 6.8527, sb.getRupa(Planet.Moon), 0.001);
        assertEquals("Mars Rupa", 6.8882, sb.getRupa(Planet.Mars), 0.001);
        assertEquals("Mercury Rupa", 7.4807, sb.getRupa(Planet.Mercury), 0.001);
        assertEquals("Jupiter Rupa", 6.5008, sb.getRupa(Planet.Jupiter), 0.001);
        assertEquals("Venus Rupa", 7.1294, sb.getRupa(Planet.Venus), 0.001);
        assertEquals("Saturn Rupa", 7.3468, sb.getRupa(Planet.Saturn), 0.001);

        assertEquals("Sun Rank", Integer.valueOf(5), sb.getShadBalaRank(Planet.Sun));
        assertEquals("Moon Rank", Integer.valueOf(4), sb.getShadBalaRank(Planet.Moon));
        assertEquals("Mars Rank", Integer.valueOf(2), sb.getShadBalaRank(Planet.Mars));
        assertEquals("Mercury Rank", Integer.valueOf(6), sb.getShadBalaRank(Planet.Mercury));
        assertEquals("Jupiter Rank", Integer.valueOf(7), sb.getShadBalaRank(Planet.Jupiter));
        assertEquals("Venus Rank", Integer.valueOf(3), sb.getShadBalaRank(Planet.Venus));
        assertEquals("Saturn Rank", Integer.valueOf(1), sb.getShadBalaRank(Planet.Saturn));
    }

    public void testPost1900BaselineSampleChart2() throws Exception {
        // Sample Chart 2 (Suba - Mar 31, 1988)
        Horoscope h = SampleHoroscopes.getHoroscope("tests/charts/sample_chart_2.ash");
        ShadBala sb = h.getShadBala();
        assertNotNull("ShadBala must be non-null for Sample Chart 2", sb);

        assertEquals("Sun Rupa", 7.3356, sb.getRupa(Planet.Sun), 0.001);
        assertEquals("Moon Rupa", 6.5093, sb.getRupa(Planet.Moon), 0.001);
        assertEquals("Mars Rupa", 5.1469, sb.getRupa(Planet.Mars), 0.001);
        assertEquals("Mercury Rupa", 6.1408, sb.getRupa(Planet.Mercury), 0.001);
        assertEquals("Jupiter Rupa", 8.1534, sb.getRupa(Planet.Jupiter), 0.001);
        assertEquals("Venus Rupa", 7.1643, sb.getRupa(Planet.Venus), 0.001);
        assertEquals("Saturn Rupa", 8.0819, sb.getRupa(Planet.Saturn), 0.001);
    }

    public void testPost1900BaselineSampleChart4() throws Exception {
        // Sample Chart 4 (Elango - Apr 17, 1957)
        Horoscope h = SampleHoroscopes.getHoroscope("tests/charts/sample_chart_4.ash");
        ShadBala sb = h.getShadBala();
        assertNotNull("ShadBala must be non-null for Sample Chart 4", sb);

        assertEquals("Sun Rupa", 8.4162, sb.getRupa(Planet.Sun), 0.001);
        assertEquals("Moon Rupa", 5.7843, sb.getRupa(Planet.Moon), 0.001);
        assertEquals("Mars Rupa", 5.4983, sb.getRupa(Planet.Mars), 0.001);
        assertEquals("Mercury Rupa", 9.5725, sb.getRupa(Planet.Mercury), 0.001);
        assertEquals("Jupiter Rupa", 6.8033, sb.getRupa(Planet.Jupiter), 0.001);
        assertEquals("Venus Rupa", 7.6832, sb.getRupa(Planet.Venus), 0.001);
        assertEquals("Saturn Rupa", 5.6276, sb.getRupa(Planet.Saturn), 0.001);
    }

    public void testPre1900HeadlessUIViews() {
        Horoscope h = createHoroscope(1869, Calendar.OCTOBER, 2, 7, 12, 21.63, 69.60, 5.5);
        ShadBala sb = h.getShadBala();
        assertNotNull("ShadBala must be non-null", sb);

        // Verify ShadBalaView can be instantiated cleanly
        ShadBalaView view = new ShadBalaView(h.getTitle(), sb, new Point(30, 20));
        assertNotNull("ShadBalaView must instantiate", view);

        // Verify ShadBalaBarView
        ShadBalaBarView barView = new ShadBalaBarView(sb);
        assertNotNull("ShadBalaBarView must instantiate", barView);
    }
}
