package app.astrosoft.core;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import app.astrosoft.beans.NumerologyAnalysis;
import app.astrosoft.beans.NumerologyAnalysis.InputMode;
import app.astrosoft.beans.NumerologyAnalysis.LetterValue;
import app.astrosoft.beans.NumerologyAnalysis.WordBreakdown;
import app.astrosoft.beans.NumerologyReading;
import app.astrosoft.consts.Alphabet;
import app.astrosoft.consts.Planet;
import app.astrosoft.util.AstroUtil;

/**
 * Stateless Chaldean / Vedic Numerology engine implementing the evaluation rules of
 * Pandit Sethuraman's <i>Athirsta Vignanam</i> (<i>அதிர்ஷ்ட விஞ்ஞானம்</i>, pp. 49–59).
 * <p>
 * Key domain rules:
 * <ul>
 *   <li><b>Initials &amp; Sub-Word Coalescing (p. 56, "பெயரை எப்படிக் கூட்டுவது?")</b>:
 *       Consecutive single-letter alphabetical initials (whether written {@code "W.V."} or
 *       {@code "W. V."}) are coalesced into a single Initials {@link WordBreakdown}
 *       ({@code W.V. = 12}), while each subsequent full word ({@code PANNATH = 29}) forms its
 *       own sub-word breakdown before summing to the overall Compound Name Number ({@code 41}).</li>
 *   <li><b>Single-Digit Totals ({@code 1} and {@code 2})</b>: Because Chapters 1 and 2 begin
 *       their compound number tables at {@code 10} and {@code 11}, totals of {@code 1} or {@code 2}
 *       have {@code primaryCompoundReading == null} and are governed directly by their
 *       Root Number ({@code 1} or {@code 2}) and Planetary Ruler ({@link Planet#Sun} or {@link Planet#Moon}).</li>
 *   <li><b>Out-of-Range Totals ({@code > 108})</b>: The book's compound table ends at
 *       {@code 108} ({@code 12 Rasis × 9 Planets}). Totals above {@code 108} populate both
 *       the primary Root Number + Planetary Ruler reading and a secondary 108-cycle wrapped
 *       reference ({@code ((sum - 1) % 108) + 1}).</li>
 *   <li><b>Date of Birth (DOB, p. 49)</b>: Evaluates both the <b>Birth Day Number</b>
 *       ({@code DD} reduced to {@code 1..9}, plus compound {@code DD} reading if {@code 3..31})
 *       and the <b>Destiny / Compound Number</b> ({@code DD + MM + YYYY} digit sum and root {@code 1..9}).</li>
 * </ul>
 */
public final class NumerologyEngine {

	private static final Pattern DOB_DMY_PATTERN = Pattern.compile("^(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})$");
	private static final Pattern DOB_YMD_PATTERN = Pattern.compile("^(\\d{4})[/\\-.](\\d{1,2})[/\\-.](\\d{1,2})$");
	private static final Pattern PURE_NUMBER_PATTERN = Pattern.compile("^[0-9\\s.\\-]+$");
	private static final Pattern DIRECT_COMPOUND_NUMBER_PATTERN = Pattern.compile("^[1-9]\\d{0,2}$");

	private NumerologyEngine() {
	}

	public static NumerologyAnalysis analyze(String input) {
		if (input == null || input.isBlank()) {
			return emptyAnalysis(input == null ? "" : input);
		}
		String trimmed = input.trim();

		// 1. Check Date of Birth (DOB) mode — reject invalid calendar dates explicitly
		int[] dmy = parseValidDob(trimmed);
		if (dmy != null) {
			return analyzeDob(trimmed, dmy[0], dmy[1], dmy[2]);
		}
		if (matchesDobPattern(trimmed)) {
			return analysisWithMode(InputMode.INVALID_DATE, trimmed);
		}

		// 2. Check Pure Number mode (digits/spaces/dots/hyphens only, no letters)
		if (PURE_NUMBER_PATTERN.matcher(trimmed).matches() && containsAsciiDigit(trimmed)) {
			return analyzeNumber(trimmed);
		}

		// 3. Name / Alphanumeric mode
		return analyzeName(trimmed);
	}

	private static NumerologyAnalysis emptyAnalysis(String raw) {
		return analysisWithMode(InputMode.EMPTY, raw);
	}

	private static NumerologyAnalysis analysisWithMode(InputMode mode, String raw) {
		return new NumerologyAnalysis(
				mode,
				raw,
				0,
				0,
				null,
				null,
				null,
				null,
				null,
				null,
				null,
				null,
				null,
				null,
				Collections.emptyList());
	}

	private static boolean matchesDobPattern(String trimmed) {
		return DOB_DMY_PATTERN.matcher(trimmed).matches() || DOB_YMD_PATTERN.matcher(trimmed).matches();
	}

	private static int[] parseValidDob(String trimmed) {
		Matcher dmy = DOB_DMY_PATTERN.matcher(trimmed);
		if (dmy.matches()) {
			int day = Integer.parseInt(dmy.group(1));
			int month = Integer.parseInt(dmy.group(2));
			int year = Integer.parseInt(dmy.group(3));
			if (isValidCalendarDate(day, month, year)) {
				return new int[] { day, month, year };
			}
		}
		Matcher ymd = DOB_YMD_PATTERN.matcher(trimmed);
		if (ymd.matches()) {
			int year = Integer.parseInt(ymd.group(1));
			int month = Integer.parseInt(ymd.group(2));
			int day = Integer.parseInt(ymd.group(3));
			if (isValidCalendarDate(day, month, year)) {
				return new int[] { day, month, year };
			}
		}
		return null;
	}

	private static boolean isValidCalendarDate(int day, int month, int year) {
		if (year < 1000 || year > 9999) {
			return false;
		}
		try {
			LocalDate.of(year, month, day);
			return true;
		} catch (DateTimeException e) {
			return false;
		}
	}

	private static boolean containsAsciiDigit(String s) {
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c >= '0' && c <= '9') {
				return true;
			}
		}
		return false;
	}

	private static NumerologyAnalysis analyzeDob(String raw, int day, int month, int year) {
		NumerologyReadingsRepository repo = NumerologyReadingsRepository.getInstance();

		int birthDayRoot = AstroUtil.toNumeroNum(day);
		Planet birthDayRuler = Planet.ofNumeroNumber(birthDayRoot);
		NumerologyReading birthDayCompoundReading = lookupCompoundReading(repo, day);
		NumerologyReading birthDayRulerReading = repo.getRulerReading(birthDayRoot);

		String digitsOnly = String.format("%02d%02d%04d", day, month, year);
		int destinySum = 0;
		for (int i = 0; i < digitsOnly.length(); i++) {
			destinySum += (digitsOnly.charAt(i) - '0');
		}
		int destinyRoot = AstroUtil.toNumeroNum(destinySum);
		Planet destinyRuler = Planet.ofNumeroNumber(destinyRoot);

		NumerologyReading primaryCompound = lookupCompoundReading(repo, destinySum);
		NumerologyReading rulerReading = repo.getRulerReading(destinyRoot);

		return new NumerologyAnalysis(
				InputMode.DOB,
				raw,
				destinySum,
				destinyRoot,
				destinyRuler,
				null,
				day,
				birthDayRoot,
				birthDayRuler,
				birthDayCompoundReading,
				birthDayRulerReading,
				primaryCompound,
				null,
				rulerReading,
				Collections.emptyList());
	}

	private static NumerologyAnalysis analyzeNumber(String raw) {
		StringBuilder digits = new StringBuilder();
		for (int i = 0; i < raw.length(); i++) {
			char c = raw.charAt(i);
			if (c >= '0' && c <= '9') {
				digits.append(c);
			}
		}
		if (digits.isEmpty()) {
			return emptyAnalysis(raw);
		}

		int compoundSum = -1;
		if (DIRECT_COMPOUND_NUMBER_PATTERN.matcher(raw).matches()) {
			int directVal = Integer.parseInt(raw);
			if (directVal >= 1 && directVal <= 108) {
				compoundSum = directVal;
			}
		}
		if (compoundSum < 0) {
			compoundSum = 0;
			for (int i = 0; i < digits.length(); i++) {
				compoundSum += (digits.charAt(i) - '0');
			}
		}

		if (compoundSum <= 0) {
			return emptyAnalysis(raw);
		}

		NumerologyReadingsRepository repo = NumerologyReadingsRepository.getInstance();
		int root = AstroUtil.toNumeroNum(compoundSum);
		Planet ruler = Planet.ofNumeroNumber(root);
		NumerologyReading rulerReading = repo.getRulerReading(root);
		NumerologyReading primaryCompound = lookupCompoundReading(repo, compoundSum);
		Integer wrappedNum = computeWrappedCompoundNumber(compoundSum);
		NumerologyReading wrappedReading = lookupCompoundReading(repo, wrappedNum);

		return new NumerologyAnalysis(
				InputMode.NUMBER,
				raw,
				compoundSum,
				root,
				ruler,
				wrappedNum,
				null,
				null,
				null,
				null,
				null,
				primaryCompound,
				wrappedReading,
				rulerReading,
				Collections.emptyList());
	}

	private static NumerologyAnalysis analyzeName(String raw) {
		String[] rawParts = raw.split("[\\s./\\-]+");
		List<String> validParts = new ArrayList<>();
		for (String part : rawParts) {
			StringBuilder cleaned = new StringBuilder();
			for (int i = 0; i < part.length(); i++) {
				char c = part.charAt(i);
				if (Alphabet.isChaldeanLetter(c) || (c >= '0' && c <= '9')) {
					cleaned.append(c);
				}
			}
			if (!cleaned.isEmpty()) {
				validParts.add(cleaned.toString());
			}
		}

		if (validParts.isEmpty()) {
			return emptyAnalysis(raw);
		}

		// Coalesce runs of >= 2 consecutive single-letter alphabetical tokens into Initials
		List<WordBreakdown> breakdowns = new ArrayList<>();
		int idx = 0;
		while (idx < validParts.size()) {
			String token = validParts.get(idx);
			if (isSingleLetterAlpha(token)) {
				int runEnd = idx + 1;
				while (runEnd < validParts.size() && isSingleLetterAlpha(validParts.get(runEnd))) {
					runEnd++;
				}
				int runLen = runEnd - idx;
				if (runLen >= 2) {
					StringBuilder displayToken = new StringBuilder();
					StringBuilder combinedChars = new StringBuilder();
					for (int k = idx; k < runEnd; k++) {
						char upper = Character.toUpperCase(validParts.get(k).charAt(0));
						displayToken.append(upper).append('.');
						combinedChars.append(upper);
					}
					WordBreakdown wb = buildWordBreakdown(displayToken.toString(), combinedChars.toString());
					if (wb.compoundSum() > 0) {
						breakdowns.add(wb);
					}
				} else {
					char upper = Character.toUpperCase(token.charAt(0));
					WordBreakdown wb = buildWordBreakdown(upper + ".", String.valueOf(upper));
					if (wb.compoundSum() > 0) {
						breakdowns.add(wb);
					}
				}
				idx = runEnd;
			} else {
				WordBreakdown wb = buildWordBreakdown(token.toUpperCase(), token);
				if (wb.compoundSum() > 0) {
					breakdowns.add(wb);
				}
				idx++;
			}
		}

		int totalSum = 0;
		for (WordBreakdown wb : breakdowns) {
			totalSum += wb.compoundSum();
		}
		if (totalSum <= 0) {
			return emptyAnalysis(raw);
		}

		NumerologyReadingsRepository repo = NumerologyReadingsRepository.getInstance();
		int root = AstroUtil.toNumeroNum(totalSum);
		Planet ruler = Planet.ofNumeroNumber(root);
		NumerologyReading rulerReading = repo.getRulerReading(root);
		NumerologyReading primaryCompound = lookupCompoundReading(repo, totalSum);
		Integer wrappedNum = computeWrappedCompoundNumber(totalSum);
		NumerologyReading wrappedReading = lookupCompoundReading(repo, wrappedNum);

		return new NumerologyAnalysis(
				InputMode.NAME,
				raw,
				totalSum,
				root,
				ruler,
				wrappedNum,
				null,
				null,
				null,
				null,
				null,
				primaryCompound,
				wrappedReading,
				rulerReading,
				Collections.unmodifiableList(breakdowns));
	}

	private static boolean isSingleLetterAlpha(String token) {
		return token.length() == 1 && Alphabet.isChaldeanLetter(token.charAt(0));
	}

	private static WordBreakdown buildWordBreakdown(String displayToken, String charsSource) {
		List<LetterValue> letters = new ArrayList<>();
		int sum = 0;
		for (int i = 0; i < charsSource.length(); i++) {
			char c = charsSource.charAt(i);
			if (Alphabet.isChaldeanLetter(c)) {
				char upper = Character.toUpperCase(c);
				int val = Alphabet.numeroValOfOrZero(upper);
				letters.add(new LetterValue(upper, val));
				sum += val;
			} else if (c >= '0' && c <= '9') {
				int val = c - '0';
				letters.add(new LetterValue(c, val));
				sum += val;
			}
		}
		if (sum <= 0) {
			return new WordBreakdown(displayToken, Collections.emptyList(), 0, 0, null, null, null, null, null);
		}
		NumerologyReadingsRepository repo = NumerologyReadingsRepository.getInstance();
		int root = AstroUtil.toNumeroNum(sum);
		Planet ruler = Planet.ofNumeroNumber(root);
		NumerologyReading compoundReading = lookupCompoundReading(repo, sum);
		NumerologyReading rulerReading = repo.getRulerReading(root);
		Integer wrappedNum = computeWrappedCompoundNumber(sum);
		NumerologyReading wrappedReading = lookupCompoundReading(repo, wrappedNum);
		return new WordBreakdown(
				displayToken,
				Collections.unmodifiableList(letters),
				sum,
				root,
				ruler,
				compoundReading,
				rulerReading,
				wrappedNum,
				wrappedReading);
	}

	private static Integer computeWrappedCompoundNumber(int sum) {
		return sum > 108 ? ((sum - 1) % 108) + 1 : null;
	}

	private static NumerologyReading lookupCompoundReading(NumerologyReadingsRepository repo, Integer number) {
		return (number != null && number >= 3 && number <= 108) ? repo.getCompoundReading(number) : null;
	}
}
