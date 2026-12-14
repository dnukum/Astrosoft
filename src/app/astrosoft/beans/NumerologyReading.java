package app.astrosoft.beans;

import app.astrosoft.consts.Language;
import app.astrosoft.consts.NumerologyVerdict;
import app.astrosoft.consts.Planet;

/**
 * Immutable bilingual reading entry from <i>Athirsta Vignanam</i>, representing either:
 * <ul>
 *   <li>a <b>Planetary Ruler general nature</b> ({@code number == rootNumber} in {@code 1..9},
 *       {@code verdict == null}), or</li>
 *   <li>a <b>Compound Name Number signification</b> ({@code number} in {@code 3..108},
 *       {@code rootNumber} in {@code 1..9}, and a non-null {@link NumerologyVerdict}).</li>
 * </ul>
 */
public record NumerologyReading(
		int number,
		int rootNumber,
		Planet planet,
		NumerologyVerdict verdict,
		String summaryEn,
		String summaryTa) {

	/**
	 * Returns the localized signification text for the requested UI {@link Language},
	 * falling back to English if the Tamil text is absent.
	 */
	public String getSummary(Language lang) {
		if (lang == Language.TAMIL && summaryTa != null && !summaryTa.isBlank()) {
			return summaryTa;
		}
		return summaryEn != null ? summaryEn : "";
	}
}
