/**
 * Alphabet.java
 * Created On 2007, May 3, 2007 10:14:15 PM
 * @author E. Rajasekar
 */

package app.astrosoft.consts;

/**
 * Chaldean / Vedic Numerology letter-to-number table (1..8) as used in
 * Pandit Sethuraman's <i>Athirsta Vignanam</i> (p. 56).
 * <p>
 * In the Chaldean system, no English letters are assigned to {@code 9}
 * (ruled by Mars), though {@code 9} still arises as a digital root of letter sums.
 */
public enum Alphabet {

	A(1),I(1),J(1),Q(1),Y(1),
	B(2),K(2),R(2),
	C(3),G(3),L(3),S(3),
	D(4),M(4),T(4),
	E(5),H(5),N(5),X(5),
	U(6),V(6),W(6),
	O(7),Z(7),
	F(8),P(8)
	;
	
	private int numeroVal;
	
	private Alphabet(int val){
		numeroVal = val;
	}
	
	public static Alphabet ofChar(char c){
		return Enum.valueOf(Alphabet.class, String.valueOf(Character.toUpperCase(c)));
	}
	
	public int getNumeroVal() {
		return numeroVal;
	}
	
	public static int numeroValOf(char c){
		return Alphabet.ofChar(c).numeroVal;
	}

	/**
	 * Returns {@code true} only for ASCII English letters {@code A..Z} or {@code a..z}
	 * mapped by the Chaldean table. Prevents {@link IllegalArgumentException} when
	 * non-ASCII (e.g. Tamil Unicode) characters are encountered.
	 */
	public static boolean isChaldeanLetter(char c){
		return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
	}

	/**
	 * Safely returns the Chaldean value (1..8) for an ASCII English letter,
	 * or {@code 0} for any non-Chaldean character.
	 */
	public static int numeroValOfOrZero(char c){
		return isChaldeanLetter(c) ? ofChar(c).numeroVal : 0;
	}
	
}
