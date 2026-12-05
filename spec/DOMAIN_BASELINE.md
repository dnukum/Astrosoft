# Astrosoft Domain Baseline (B.V. Raman Canonical Reference)

> **Single Source of Truth:** When classical Jyotish texts or external ephemeris/reference libraries (e.g., BPHS, PyJHora) disagree, **B.V. Raman** (*Hindu Predictive Astrology*, *Graha and Bhava Balas*) is the authoritative baseline for Astrosoft.

---

## 1. Whole-Sign Planetary Dignity & Moolatrikona

Implemented in [`Planet.java`](file:///Users/mukunds100/Dev/Astrosoft2/src/app/astrosoft/consts/Planet.java#L135-L189) and [`PlanetStatusCalculator.java`](file:///Users/mukunds100/Dev/Astrosoft2/src/app/astrosoft/core/PlanetStatusCalculator.java#L30-L50).

- **Scope:** Whole-sign evaluation for the 7 classical planets (`Sun`–`Saturn`).
- **Precedence:** `EXALTED` (`Ex`) > `DEBILITATED` (`Db`) > `MOOLATRIKONA` (`Mt`) > `OWN` (`Own`) > `NONE` (see [`Dignity.java`](file:///Users/mukunds100/Dev/Astrosoft2/src/app/astrosoft/consts/Dignity.java)).
- **Rahu / Ketu / Ascendant:** Excluded from dignity and Vargottama (`Dignity.NONE`, `isVargottama = false`), following B.V. Raman (*Graha and Bhava Balas* excludes nodes from Shad-Bala dignity tables).

| Planet | Exalted (`exaltedRasi`) | Debilitated (`debilitatedRasi`) | Moolatrikona (`moolaTrikonaRasi`) |
|---|---|---|---|
| **Sun** | `Mesha` (Aries) | `Thula` (Libra) | `Simha` (Leo) |
| **Moon** | `Vrishabha` (Taurus) | `Vrichika` (Scorpio) | `Vrishabha` (Taurus) |
| **Mars** | `Makara` (Capricorn) | `Kataka` (Cancer) | `Mesha` (Aries) |
| **Mercury** | `Kanya` (Virgo) | `Meena` (Pisces) | `Kanya` (Virgo) |
| **Jupiter** | `Kataka` (Cancer) | `Makara` (Capricorn) | `Dhanus` (Sagittarius) |
| **Venus** | `Meena` (Pisces) | `Kanya` (Virgo) | `Thula` (Libra) |
| **Saturn** | `Thula` (Libra) | `Mesha` (Aries) | `Kumbha` (Aquarius) |

### Noted Discrepancies (vs. Degree-Based Texts & PyJHora)
- **Whole-sign shadowing:** Under whole-sign precedence (`Ex > Db > Mt > Own`), Moon in Taurus and Mercury in Virgo report `Ex` across $0^\circ\text{–}30^\circ$, and Sun in Leo, Mars in Aries, Jupiter in Sagittarius, Venus in Libra, and Saturn in Aquarius report `Mt` across $0^\circ\text{–}30^\circ$.
- **Degree-based Moolatrikona ranges (for reference when degree-level strength is needed):**
  - **Moon in Taurus:** B.V. Raman gives $0^\circ\text{–}3^\circ$ Exaltation and **$4^\circ\text{–}30^\circ$** Moolatrikona (BPHS / PyJHora use $3^\circ\text{–}30^\circ$).
  - **Mercury in Virgo:** B.V. Raman gives $0^\circ\text{–}15^\circ$ Exaltation, **$16^\circ\text{–}20^\circ$** Moolatrikona, $21^\circ\text{–}30^\circ$ Own (PyJHora uses $15^\circ\text{–}20^\circ$ Moolatrikona).
- **Rahu / Ketu:** PyJHora assigns Exaltation/Debilitation/Moolatrikona to Rahu and Ketu; Astrosoft intentionally leaves them as `Dignity.NONE`.

---

## 2. Combustion (`Asta`) Orbs

Implemented in [`PlanetaryInfo.calcCombustion()`](file:///Users/mukunds100/Dev/Astrosoft2/src/app/astrosoft/beans/PlanetaryInfo.java#L132-L172) per B.V. Raman (*Hindu Predictive Astrology*). Evaluated as angular separation $\Delta\lambda \le \text{orb}$ from the Sun (`Sun`, `Rahu`, `Ketu`, and `Ascendant` are never combust).

| Planet | Direct Orb | Retrograde Orb | PyJHora Discrepancy Note |
|---|---|---|---|
| **Moon** | $12^\circ$ | $12^\circ$ | Matches |
| **Mars** | $17^\circ$ | $17^\circ$ | PyJHora uses $8^\circ$ when retrograde |
| **Mercury** | $14^\circ$ | $12^\circ$ | Matches |
| **Jupiter** | $11^\circ$ | $11^\circ$ | PyJHora uses $10^\circ$ direct (swapped with Venus) |
| **Venus** | $10^\circ$ | $8^\circ$ | PyJHora uses $11^\circ$ direct (swapped with Jupiter) |
| **Saturn** | $15^\circ$ | $15^\circ$ | PyJHora uses $16^\circ$ when retrograde |

---

## 3. Vargottama & Ashtakavarga Ordering

- **Vargottama (`V`):** Classical 7 planets (`Sun`–`Saturn`) only, when D1 sign equals D9 (Navamsa) sign ([`PlanetStatusCalculator.isVargottama`](file:///Users/mukunds100/Dev/Astrosoft2/src/app/astrosoft/core/PlanetStatusCalculator.java#L92-L97)).
- **Ashtakavarga Prasthara Row Order:** `Saturn, Jupiter, Mars, Sun, Venus, Mercury, Moon, Ascendant` per B.V. Raman ([`Planet.prastharaContributors()`](file:///Users/mukunds100/Dev/Astrosoft2/src/app/astrosoft/consts/Planet.java#L100-L102)).
