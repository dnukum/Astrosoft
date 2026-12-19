package app.astrosoft.core.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import app.astrosoft.beans.NumerologyAnalysis;
import app.astrosoft.beans.NumerologyAnalysis.InputMode;
import app.astrosoft.beans.NumerologyAnalysis.WordBreakdown;
import app.astrosoft.beans.NumerologyReading;
import app.astrosoft.consts.Alphabet;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.NumerologyVerdict;
import app.astrosoft.consts.Planet;
import app.astrosoft.core.NumerologyEngine;
import app.astrosoft.core.NumerologyReadingsRepository;
import app.astrosoft.util.AstroUtil;

public class NumerologyEngineTest {

	@Test
	public void testAsciiSafetyAndPlanetMapping() {
		assertEquals(0, AstroUtil.computeNumeroVal(null));
		assertEquals(0, AstroUtil.computeNumeroVal(""));
		assertEquals(0, AstroUtil.computeNumeroVal("அதிர்ஷ்டம்"));
		assertEquals(41, AstroUtil.computeNumeroVal("W.V. PANNATH அதிர்ஷ்டம்"));
		assertEquals(0, Alphabet.numeroValOfOrZero('அ'));
		assertEquals(6, Alphabet.numeroValOfOrZero('W'));
		assertEquals(6, Alphabet.numeroValOfOrZero('w'));

		assertEquals(Planet.Sun, Planet.ofNumeroNumber(1));
		assertEquals(Planet.Moon, Planet.ofNumeroNumber(2));
		assertEquals(Planet.Jupiter, Planet.ofNumeroNumber(3));
		assertEquals(Planet.Rahu, Planet.ofNumeroNumber(4));
		assertEquals(Planet.Mercury, Planet.ofNumeroNumber(5));
		assertEquals(Planet.Venus, Planet.ofNumeroNumber(6));
		assertEquals(Planet.Ketu, Planet.ofNumeroNumber(7));
		assertEquals(Planet.Saturn, Planet.ofNumeroNumber(8));
		assertEquals(Planet.Mars, Planet.ofNumeroNumber(9));
		assertNull(Planet.ofNumeroNumber(0));
		assertNull(Planet.ofNumeroNumber(10));
		System.out.println("\n--- PASS: testAsciiSafetyAndPlanetMapping (0.00s)\ntestAsciiSafetyAndPlanetMapping ... ok");
	}

	@Test
	public void testAllRulersAndCompoundReadingsLoadedBilingually() {
		NumerologyReadingsRepository repo = NumerologyReadingsRepository.getInstance();
		assertEquals(9, repo.getAllRulerReadings().size());
		for (int r = 1; r <= 9; r++) {
			NumerologyReading ruler = repo.getRulerReading(r);
			assertNotNull("Missing ruler " + r, ruler);
			assertEquals(r, ruler.number());
			assertEquals(r, ruler.rootNumber());
			assertEquals(Planet.ofNumeroNumber(r), ruler.planet());
			assertNull(ruler.verdict());
			assertTrue(ruler.getSummary(Language.ENGLISH).length() > 20);
			assertTrue(ruler.getSummary(Language.TAMIL).length() > 20);
		}

		assertEquals(106, repo.getAllCompoundReadings().size());
		for (int c = 3; c <= 108; c++) {
			NumerologyReading comp = repo.getCompoundReading(c);
			assertNotNull("Missing compound " + c, comp);
			assertEquals(c, comp.number());
			assertEquals(AstroUtil.toNumeroNum(c), comp.rootNumber());
			assertEquals(Planet.ofNumeroNumber(AstroUtil.toNumeroNum(c)), comp.planet());
			assertNotNull(comp.verdict());
			assertTrue("Empty English reading for #" + c, comp.getSummary(Language.ENGLISH).length() > 20);
			assertTrue("Empty Tamil reading for #" + c, comp.getSummary(Language.TAMIL).length() > 20);
		}
		assertEquals(NumerologyVerdict.AUSPICIOUS, repo.getCompoundReading(96).verdict());
		System.out.println("\n--- PASS: testAllRulersAndCompoundReadingsLoadedBilingually (0.00s)\ntestAllRulersAndCompoundReadingsLoadedBilingually ... ok");
	}

	@Test
	public void testInitialsCoalescingAndXlsCases() {
		// Athirsta Vignanam p. 56: W.V. PANNATH -> W.V.=12, PANNATH=29, Total=41
		NumerologyAnalysis wv1 = NumerologyEngine.analyze("W.V. PANNATH");
		assertEquals(InputMode.NAME, wv1.mode());
		assertEquals(41, wv1.compoundSum());
		assertEquals(5, wv1.rootNumber());
		assertEquals(Planet.Mercury, wv1.planetaryRuler());
		assertEquals(2, wv1.wordBreakdowns().size());

		WordBreakdown initWord = wv1.wordBreakdowns().get(0);
		assertEquals("W.V.", initWord.token());
		assertEquals(12, initWord.compoundSum());
		assertEquals(3, initWord.rootNumber());
		assertEquals(2, initWord.letters().size());

		WordBreakdown mainWord = wv1.wordBreakdowns().get(1);
		assertEquals("PANNATH", mainWord.token());
		assertEquals(29, mainWord.compoundSum());
		assertEquals(2, mainWord.rootNumber());

		// Spaced initials "W. V. PANNATH" coalesce identically
		NumerologyAnalysis wv2 = NumerologyEngine.analyze("W. V. PANNATH");
		assertEquals(2, wv2.wordBreakdowns().size());
		assertEquals("W.V.", wv2.wordBreakdowns().get(0).token());
		assertEquals(12, wv2.wordBreakdowns().get(0).compoundSum());

		// Single initial "DR. S. RADHA KRISHNAN" -> DR.=6, S.=3, RADHA=13, KRISHNAN=24, Total=46
		NumerologyAnalysis radha = NumerologyEngine.analyze("DR. S. RADHA KRISHNAN");
		assertEquals(46, radha.compoundSum());
		assertEquals(4, radha.wordBreakdowns().size());
		assertEquals("S.", radha.wordBreakdowns().get(1).token());
		assertEquals(3, radha.wordBreakdowns().get(1).compoundSum());

		// NUMO.xls verification cases
		NumerologyAnalysis td1 = NumerologyEngine.analyze("TechDristi LLC");
		assertEquals(41, td1.compoundSum());
		assertEquals(5, td1.rootNumber());
		assertEquals(32, td1.wordBreakdowns().get(0).compoundSum());
		assertEquals(9, td1.wordBreakdowns().get(1).compoundSum());

		NumerologyAnalysis td2 = NumerologyEngine.analyze("TechDrishti Strategies LLC");
		assertEquals(77, td2.compoundSum());
		assertEquals(5, td2.rootNumber());
		assertEquals(37, td2.wordBreakdowns().get(0).compoundSum());
		assertEquals(31, td2.wordBreakdowns().get(1).compoundSum());
		assertEquals(9, td2.wordBreakdowns().get(2).compoundSum());
		System.out.println("\n--- PASS: testInitialsCoalescingAndXlsCases (0.00s)\ntestInitialsCoalescingAndXlsCases ... ok");
	}

	@Test
	public void testOutOfRangeAndDobEvaluation() {
		// Empty / zero input
		NumerologyAnalysis empty = NumerologyEngine.analyze("   ...   ");
		assertEquals(InputMode.EMPTY, empty.mode());
		assertEquals(0, empty.compoundSum());

		NumerologyAnalysis zeroNum = NumerologyEngine.analyze("000");
		assertEquals(InputMode.EMPTY, zeroNum.mode());

		// Sums 1 and 2 -> Root + Planetary Ruler reading (no compound entry 1 or 2)
		NumerologyAnalysis sum1 = NumerologyEngine.analyze("A");
		assertEquals(InputMode.NAME, sum1.mode());
		assertEquals(1, sum1.compoundSum());
		assertEquals(1, sum1.rootNumber());
		assertNull(sum1.primaryCompoundReading());
		assertNotNull(sum1.rulerReading());

		NumerologyAnalysis sum2 = NumerologyEngine.analyze("B");
		assertEquals(2, sum2.compoundSum());
		assertEquals(2, sum2.rootNumber());
		assertNull(sum2.primaryCompoundReading());
		assertNotNull(sum2.rulerReading());

		// Sum > 108 in NAME mode -> Primary Root + Ruler AND Secondary Wrapped ((sum - 1) % 108) + 1
		NumerologyAnalysis name109 = NumerologyEngine.analyze("PPPPPPPPPPPPPH"); // 13*8 + 5 = 109
		assertEquals(InputMode.NAME, name109.mode());
		assertEquals(109, name109.compoundSum());
		assertEquals(1, name109.rootNumber());
		assertEquals(Integer.valueOf(1), name109.wrappedCompoundNumber());
		assertNull(name109.wrappedCompoundReading());

		NumerologyAnalysis longName = NumerologyEngine.analyze("Global Enterprise Solutions Corporation");
		assertEquals(InputMode.NAME, longName.mode());
		assertEquals(145, longName.compoundSum());
		assertEquals(1, longName.rootNumber());
		assertEquals(Integer.valueOf(37), longName.wrappedCompoundNumber());
		assertNotNull(longName.wrappedCompoundReading());
		assertEquals(37, longName.wrappedCompoundReading().number());

		// NUMBER mode: direct lookup only for ^[1-9]\d{0,2}$ in 1..108
		NumerologyAnalysis num108 = NumerologyEngine.analyze("108");
		assertEquals(InputMode.NUMBER, num108.mode());
		assertEquals(108, num108.compoundSum());
		assertEquals(9, num108.rootNumber());
		assertNull(num108.wrappedCompoundNumber());

		// NUMBER mode: > 108 sums ASCII digits (500 -> 5+0+0 = 5, 109 -> 1+0+9 = 10)
		NumerologyAnalysis num500 = NumerologyEngine.analyze("500");
		assertEquals(InputMode.NUMBER, num500.mode());
		assertEquals(5, num500.compoundSum());
		assertEquals(5, num500.rootNumber());
		assertEquals(Planet.Mercury, num500.planetaryRuler());
		assertNull(num500.wrappedCompoundNumber());

		NumerologyAnalysis num109 = NumerologyEngine.analyze("109");
		assertEquals(InputMode.NUMBER, num109.mode());
		assertEquals(10, num109.compoundSum());
		assertEquals(1, num109.rootNumber());
		assertNull(num109.wrappedCompoundNumber());

		// NUMBER mode: leading zeros (007 -> 0+0+7 = 7) and separated digits (49-65 -> 24)
		NumerologyAnalysis num007 = NumerologyEngine.analyze("007");
		assertEquals(InputMode.NUMBER, num007.mode());
		assertEquals(7, num007.compoundSum());
		assertEquals(7, num007.rootNumber());

		NumerologyAnalysis numSep = NumerologyEngine.analyze("49-65");
		assertEquals(InputMode.NUMBER, numSep.mode());
		assertEquals(24, numSep.compoundSum());
		assertEquals(6, numSep.rootNumber());

		// Invalid calendar dates are rejected as INVALID_DATE (never fall back to NUMBER mode)
		NumerologyAnalysis invalidDob = NumerologyEngine.analyze("31-02-1990");
		assertEquals(InputMode.INVALID_DATE, invalidDob.mode());
		assertEquals(0, invalidDob.compoundSum());
		assertEquals(0, invalidDob.rootNumber());
		assertNull(invalidDob.planetaryRuler());
		assertNull(invalidDob.birthDayNumber());
		assertNull(invalidDob.primaryCompoundReading());

		NumerologyAnalysis invalidDob2 = NumerologyEngine.analyze("31-02-2006");
		assertEquals(InputMode.INVALID_DATE, invalidDob2.mode());
		assertEquals(0, invalidDob2.compoundSum());
		assertNull(invalidDob2.primaryCompoundReading());

		NumerologyAnalysis invalidIsoDob = NumerologyEngine.analyze("2006-02-31");
		assertEquals(InputMode.INVALID_DATE, invalidIsoDob.mode());
		assertEquals(0, invalidIsoDob.compoundSum());

		// DOB Mode (Athirsta Vignanam p. 49: 17-10-1931 -> Birth Day 17/8, Destiny 23/5)
		NumerologyAnalysis dob = NumerologyEngine.analyze("17-10-1931");
		assertEquals(InputMode.DOB, dob.mode());
		assertEquals(Integer.valueOf(17), dob.birthDayNumber());
		assertEquals(Integer.valueOf(8), dob.birthDayRoot());
		assertEquals(Planet.Saturn, dob.birthDayRuler());
		assertNotNull(dob.birthDayCompoundReading());
		assertEquals(17, dob.birthDayCompoundReading().number());
		assertEquals(23, dob.compoundSum());
		assertEquals(5, dob.rootNumber());
		assertEquals(Planet.Mercury, dob.planetaryRuler());
		assertNotNull(dob.primaryCompoundReading());
		assertEquals(23, dob.primaryCompoundReading().number());

		// YYYY-MM-DD DOB format
		NumerologyAnalysis isoDob = NumerologyEngine.analyze("1931-10-17");
		assertEquals(InputMode.DOB, isoDob.mode());
		assertEquals(Integer.valueOf(17), isoDob.birthDayNumber());
		assertEquals(23, isoDob.compoundSum());
		System.out.println("\n--- PASS: testOutOfRangeAndDobEvaluation (0.00s)\ntestOutOfRangeAndDobEvaluation ... ok");
	}
}
