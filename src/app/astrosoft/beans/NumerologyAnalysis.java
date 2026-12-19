package app.astrosoft.beans;

import java.util.List;

import app.astrosoft.consts.Planet;

/**
 * Complete result of evaluating an input string in {@link app.astrosoft.core.NumerologyEngine}.
 * <p>
 * Supports four auto-detected modes ({@link InputMode}):
 * <ul>
 *   <li>{@link InputMode#EMPTY}: Blank input or input containing no Chaldean letters/digits.</li>
 *   <li>{@link InputMode#NAME}: Name / alphanumeric string broken into sub-words and initials
 *       per <i>Athirsta Vignanam</i> (p. 56), with per-word and overall compound/root/ruler readings.</li>
 *   <li>{@link InputMode#DOB}: Calendar date ({@code DD-MM-YYYY}, {@code DD/MM/YYYY}, {@code DD.MM.YYYY},
 *       or {@code YYYY-MM-DD}) evaluated for both <b>Birth Day Number</b> ({@code DD}) and
 *       <b>Destiny / Compound Number</b> ({@code DD + MM + YYYY} digit sum) per p. 49.</li>
 *   <li>{@link InputMode#NUMBER}: Pure numeric input evaluated directly as a compound number (1–108)
 *       or summed across digits (values {@code > 108}, leading zeros, or separated digit groups).</li>
 *   <li>{@link InputMode#INVALID_DATE}: Input matching a date format ({@code DD-MM-YYYY} or {@code YYYY-MM-DD})
 *       that is not a valid calendar date (e.g. {@code 31-02-2006}).</li>
 * </ul>
 * For any compound total {@code > 108}, both the primary Root Number + Planetary Ruler reading and
 * the secondary 108-cycle wrapped reference ({@code ((sum - 1) % 108) + 1}) are populated.
 */
public record NumerologyAnalysis(
		InputMode mode,
		String rawInput,
		int compoundSum,
		int rootNumber,
		Planet planetaryRuler,
		Integer wrappedCompoundNumber,
		Integer birthDayNumber,
		Integer birthDayRoot,
		Planet birthDayRuler,
		NumerologyReading birthDayCompoundReading,
		NumerologyReading birthDayRulerReading,
		NumerologyReading primaryCompoundReading,
		NumerologyReading wrappedCompoundReading,
		NumerologyReading rulerReading,
		List<WordBreakdown> wordBreakdowns) {

	public enum InputMode {
		EMPTY,
		NAME,
		DOB,
		NUMBER,
		INVALID_DATE
	}

	/**
	 * Single character and its Chaldean numeric value (1..8 for A..Z, 0..9 for digits)
	 * rendered as a cell in the letter breakdown strip.
	 */
	public record LetterValue(char character, int value) {
	}

	/**
	 * Chaldean sub-total and reading breakdown for one sub-word or coalesced initials block
	 * (e.g. {@code "W.V." -> 12}, {@code "PANNATH" -> 29}).
	 */
	public record WordBreakdown(
			String token,
			List<LetterValue> letters,
			int compoundSum,
			int rootNumber,
			Planet ruler,
			NumerologyReading compoundReading,
			NumerologyReading rulerReading,
			Integer wrappedCompoundNumber,
			NumerologyReading wrappedCompoundReading) {
	}
}
