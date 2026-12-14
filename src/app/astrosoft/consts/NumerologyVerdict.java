package app.astrosoft.consts;

/**
 * Qualitative auspiciousness tier for a Chaldean Compound Number (3..108)
 * in Pandit Sethuraman's <i>Athirsta Vignanam</i>.
 * <ul>
 *   <li>{@link #AUSPICIOUS}: Fortunate / elevating vibration (rendered with green badge).</li>
 *   <li>{@link #MIXED}: Conditional or mixed vibration requiring caution (amber badge).</li>
 *   <li>{@link #INAUSPICIOUS}: Challenging / obstacle-prone vibration (red badge).</li>
 * </ul>
 */
public enum NumerologyVerdict {
	AUSPICIOUS(DisplayStrings.VERDICT_AUSPICIOUS_STR),
	MIXED(DisplayStrings.VERDICT_MIXED_STR),
	INAUSPICIOUS(DisplayStrings.VERDICT_INAUSPICIOUS_STR);

	private final DisplayStrings label;

	NumerologyVerdict(DisplayStrings label) {
		this.label = label;
	}

	@Override
	public String toString() {
		return label.toString();
	}

	public String toString(Language lang) {
		return label.toString(lang);
	}
}
