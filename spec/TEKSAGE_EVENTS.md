# Teksage Event Planning (Muhurtha Planner) — Standalone Reference & `Astrosoft2` Mapping

Reference: Authoritative specification of the 6 **Teksage Event Planner** (`Muhurtha`) categories and suitability rules from `Teksage-backend-latest` (`services/muhurtha_constants.py`, `services/predictions/muhurtha.py`, `services/muhurtha_reasons.py`), mapped directly to `Astrosoft2` (`app.astrosoft.consts.*`) and [BALAM_CALENDAR_FILTER_SPEC.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/BALAM_CALENDAR_FILTER_SPEC.md).

---

## 1. Overview & Zero Rule Overrides Confirmation

Teksage supports **6 event categories**:
1. **Business Decisions**
2. **Job Interview**
3. **Financial Investment**
4. **Learning New Skill**
5. **Vehicle Purchase**
6. **Travel**

### Explicit Confirmation: Zero Overrides on Rules 2–6
In Teksage, **only Rule 1 (the `EnumSet<Nakshathra>` allow-list) changes across all 6 event categories.** Rules 2 through 6 are **100% identical** for every category, with zero category-specific exceptions:

| Rule # | Rule Name | Shared Rule Across All 6 Categories (`Astrosoft2` Mapping) | Reason Code in Teksage |
| :---: | :--- | :--- | :--- |
| **1** | **Event Nakshatra** | Must belong to the category's `EnumSet<Nakshathra>` allow-list (Section 2). | `nakshatra_not_suitable` |
| **2** | **Personal Balam** | **Tara Balam:** `taraNumber != 7 && !(taraNumber == 3 && paryaya != 3)` *(3rd Paryaya Vipat allowed)*<br>**Chandra Balam:** `chandraHouse != 8`<br>*(In `Astrosoft2`, when both Person 1 and Person 2 are loaded, passes if at least one profile passes — `OR` semantics.)* | `thara_bala_excluded`<br>`chandra_bala_excluded` |
| **3** | **Solar Vara (Weekday)** | Exclude `WeekDay.Tuesday` and `WeekDay.Saturday`. | `weekday_excluded` |
| **4** | **Thithi (Lunar Day)** | Exclude `Thithi.Amavasya`, `Thithi.Pournami`, `Thithi.Prathamai`, `Thithi.Ashtami`, and `Thithi.Navami` (`thithi == Thithi.Pournami \|\| segment.isWarning()`). | `thithi_excluded` |
| **5** | **Amirthathi Yoga** | Allow **only** `AmirthathiYoga.Amirtha` and `AmirthathiYoga.Siddha` (exclude `Marana` and `Prabalarshta`). | `yoga_excluded` |
| **6** | **Auspicious Timing** | Evaluated within `Subha Hora` (`auspiciousTime`) windows with `Rahu Kala` and `Yama Kanda` subtracted. | `no_auspicious_window` |

---

## 2. Category Nakshatra Allow-Lists (`app.astrosoft.consts.Nakshathra`)

### 2.1 `Business Decisions`
- **`Magam` / `Chittirai` / `Swathi` Status:**
  - **Teksage raw list (15 stars):** `Magam`, `Chittirai`, and `Swathi` are **Excluded**.
  - **`Astrosoft2` enhanced list (18 stars, per [BALAM_CALENDAR_FILTER_SPEC.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/BALAM_CALENDAR_FILTER_SPEC.md)):** Adds the 3 general stars (`Magam`, `Chittirai`, `Swathi` from `MuhurtaEvent.General`).

```java
// Astrosoft2 Business Decisions (18 stars: Teksage 15 + Magam, Chittirai, Swathi)
public static final EnumSet<Nakshathra> BUSINESS_DECISIONS_STARS = EnumSet.of(
    Nakshathra.Ashwini,
    Nakshathra.Rohini,
    Nakshathra.Mrigasira,
    Nakshathra.Punarpoosam,
    Nakshathra.Poosam,
    Nakshathra.Magam,
    Nakshathra.Uththiram,
    Nakshathra.Hastam,
    Nakshathra.Chittirai,
    Nakshathra.Swathi,
    Nakshathra.Anusham,
    Nakshathra.Moolam,
    Nakshathra.Uththiradam,
    Nakshathra.Thiruvonam,
    Nakshathra.Avittam,
    Nakshathra.Shathayam,
    Nakshathra.Uttarattadhi,
    Nakshathra.Revathi
);

// Teksage Raw Business Decisions (15 stars, without Magam, Chittirai, Swathi)
public static final EnumSet<Nakshathra> TEKSAGE_RAW_BUSINESS_DECISIONS_STARS = EnumSet.of(
    Nakshathra.Ashwini,
    Nakshathra.Rohini,
    Nakshathra.Mrigasira,
    Nakshathra.Punarpoosam,
    Nakshathra.Poosam,
    Nakshathra.Uththiram,
    Nakshathra.Hastam,
    Nakshathra.Anusham,
    Nakshathra.Moolam,
    Nakshathra.Uththiradam,
    Nakshathra.Thiruvonam,
    Nakshathra.Avittam,
    Nakshathra.Shathayam,
    Nakshathra.Uttarattadhi,
    Nakshathra.Revathi
);
```

---

### 2.2 `Job Interview` (16 Nakshatras)
- **`Magam` / `Chittirai` / `Swathi` Status in Teksage:**
  - `Magam` (`Magha`): **Included**
  - `Chittirai` (`Chitra`): **Excluded**
  - `Swathi`: **Excluded**

```java
public static final EnumSet<Nakshathra> JOB_INTERVIEW_STARS = EnumSet.of(
    Nakshathra.Ashwini,
    Nakshathra.Rohini,
    Nakshathra.Mrigasira,
    Nakshathra.Punarpoosam,
    Nakshathra.Poosam,
    Nakshathra.Magam,
    Nakshathra.Uththiram,
    Nakshathra.Hastam,
    Nakshathra.Anusham,
    Nakshathra.Moolam,
    Nakshathra.Uththiradam,
    Nakshathra.Thiruvonam,
    Nakshathra.Avittam,
    Nakshathra.Shathayam,
    Nakshathra.Uttarattadhi,
    Nakshathra.Revathi
);
```

---

### 2.3 `Financial Investment` (15 Nakshatras)
- **`Magam` / `Chittirai` / `Swathi` Status in Teksage:**
  - `Magam` (`Magha`): **Excluded**
  - `Chittirai` (`Chitra`): **Excluded**
  - `Swathi`: **Excluded**
  *(Note: Identical to Teksage's 15-star base list for `Travel` and raw `Business Decisions`.)*

```java
public static final EnumSet<Nakshathra> FINANCIAL_INVESTMENT_STARS = EnumSet.of(
    Nakshathra.Ashwini,
    Nakshathra.Rohini,
    Nakshathra.Mrigasira,
    Nakshathra.Punarpoosam,
    Nakshathra.Poosam,
    Nakshathra.Uththiram,
    Nakshathra.Hastam,
    Nakshathra.Anusham,
    Nakshathra.Moolam,
    Nakshathra.Uththiradam,
    Nakshathra.Thiruvonam,
    Nakshathra.Avittam,
    Nakshathra.Shathayam,
    Nakshathra.Uttarattadhi,
    Nakshathra.Revathi
);
```

---

### 2.4 `Learning New Skill` (15 Nakshatras)
- **`Magam` / `Chittirai` / `Swathi` Status in Teksage:**
  - `Magam` (`Magha`): **Excluded**
  - `Chittirai` (`Chitra`): **Included**
  - `Swathi`: **Included**
  *(Note: Includes `Thiruvaadhirai` (`Ardra`), `Chittirai`, and `Swathi`; excludes `Mrigasira`, `Moolam`, and `Uththiradam`. Identical to `Astrosoft2`'s `MuhurtaEvent.EducationCommencement` in `NakshatraEventSuitability.java`.)*

```java
public static final EnumSet<Nakshathra> LEARNING_NEW_SKILL_STARS = EnumSet.of(
    Nakshathra.Ashwini,
    Nakshathra.Rohini,
    Nakshathra.Thiruvaadhirai,
    Nakshathra.Punarpoosam,
    Nakshathra.Poosam,
    Nakshathra.Uththiram,
    Nakshathra.Hastam,
    Nakshathra.Chittirai,
    Nakshathra.Swathi,
    Nakshathra.Anusham,
    Nakshathra.Thiruvonam,
    Nakshathra.Avittam,
    Nakshathra.Shathayam,
    Nakshathra.Uttarattadhi,
    Nakshathra.Revathi
);
```

---

### 2.5 `Vehicle Purchase` (15 Nakshatras — Aligned with 2021/2026 Mentorship Decks & `NakshatraEventSuitability.VehicleBuying`)
- **`Magam` / `Chittirai` / `Swathi` Status:**
  - `Magam` (`Magha`): **Included**
  - `Chittirai` (`Chitra`): **Included**
  - `Swathi`: **Included**
  *(Note: Uses `Avittam` (`Dhanishtha`) per the 2021/2026 decks and `NakshatraEventSuitability.VehicleBuying`, omitting `Moolam`, `Thiruvonam`, and `Shathayam`.)*

```java
public static final EnumSet<Nakshathra> VEHICLE_PURCHASE_STARS = EnumSet.of(
    Nakshathra.Ashwini,
    Nakshathra.Rohini,
    Nakshathra.Mrigasira,
    Nakshathra.Punarpoosam,
    Nakshathra.Poosam,
    Nakshathra.Magam,
    Nakshathra.Uththiram,
    Nakshathra.Hastam,
    Nakshathra.Chittirai,
    Nakshathra.Swathi,
    Nakshathra.Anusham,
    Nakshathra.Uththiradam,
    Nakshathra.Avittam,
    Nakshathra.Uttarattadhi,
    Nakshathra.Revathi
);
```

---

### 2.6 `Travel` (15 Nakshatras)
- **`Magam` / `Chittirai` / `Swathi` Status in Teksage:**
  - `Magam` (`Magha`): **Excluded**
  - `Chittirai` (`Chitra`): **Excluded**
  - `Swathi`: **Excluded**
  *(Note: Identical to `Astrosoft2`'s `MuhurtaEvent.Travel` in `NakshatraEventSuitability.java`.)*

```java
public static final EnumSet<Nakshathra> TRAVEL_STARS = EnumSet.of(
    Nakshathra.Ashwini,
    Nakshathra.Rohini,
    Nakshathra.Mrigasira,
    Nakshathra.Punarpoosam,
    Nakshathra.Poosam,
    Nakshathra.Uththiram,
    Nakshathra.Hastam,
    Nakshathra.Anusham,
    Nakshathra.Moolam,
    Nakshathra.Uththiradam,
    Nakshathra.Thiruvonam,
    Nakshathra.Avittam,
    Nakshathra.Shathayam,
    Nakshathra.Uttarattadhi,
    Nakshathra.Revathi
);
```

---

## 3. Complete 27-Nakshatra Cross-Reference & Category Matrix

| # | `Astrosoft2` `Nakshathra` Enum | Teksage Name | Business Decisions *(Astrosoft2 18)* | Business Decisions *(Teksage 15)* | Job Interview *(16)* | Financial Investment *(15)* | Learning New Skill *(15)* | Vehicle Purchase *(15)* | Travel *(15)* |
| :-: | :--- | :--- | :-: | :-: | :-: | :-: | :-: | :-: | :-: |
| 1 | `Ashwini` | `Ashwini` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| 2 | `Bharani` | `Bharani` | — | — | — | — | — | — | — |
| 3 | `Krithika` | `Krittika` | — | — | — | — | — | — | — |
| 4 | `Rohini` | `Rohini` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| 5 | `Mrigasira` | `Mrigasira` | ✓ | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| 6 | `Thiruvaadhirai` | `Ardra` | — | — | — | — | ✓ | — | — |
| 7 | `Punarpoosam` | `Punarvasu` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| 8 | `Poosam` | `Pushyami` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| 9 | `Ayilyam` | `Ashlesha` | — | — | — | — | — | — | — |
| 10 | **`Magam`** | **`Magha`** | **✓** | **—** | **✓** | **—** | **—** | **✓** | **—** |
| 11 | `Pooram` | `Purva Phalguni` | — | — | — | — | — | — | — |
| 12 | `Uththiram` | `Uttra Phalguni` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| 13 | `Hastam` | `Hasta` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| 14 | **`Chittirai`** | **`Chitra`** | **✓** | **—** | **—** | **—** | **✓** | **✓** | **—** |
| 15 | **`Swathi`** | **`Swathi`** | **✓** | **—** | **—** | **—** | **✓** | **✓** | **—** |
| 16 | `Vishakham` | `Vishakha` | — | — | — | — | — | — | — |
| 17 | `Anusham` | `Anuradha` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| 18 | `Kettai` | `Jyeshtha` | — | — | — | — | — | — | — |
| 19 | `Moolam` | `Moola` | ✓ | ✓ | ✓ | ✓ | — | — | ✓ |
| 20 | `Pooradam` | `Purva Ashadha` | — | — | — | — | — | — | — |
| 21 | `Uththiradam` | `Uttra Ashadha` | ✓ | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| 22 | `Thiruvonam` | `Shravana` | ✓ | ✓ | ✓ | ✓ | ✓ | — | ✓ |
| 23 | `Avittam` | `Dhanishta` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| 24 | `Shathayam` | `Shatabhisha` | ✓ | ✓ | ✓ | ✓ | ✓ | — | ✓ |
| 25 | `Poorattadhi` | `Purva Bhadrapada` | — | — | — | — | — | — | — |
| 26 | `Uttarattadhi` | `Uttra Bhadrapada` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| 27 | `Revathi` | `Revathi` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |

*(Note: 8 Nakshatras are never allowed by any Teksage category: `Bharani`, `Krithika`, `Ayilyam`, `Pooram`, `Vishakham`, `Kettai`, `Pooradam`, `Poorattadhi`.)*

---

## 4. Teksage Rating Formula (Reference Only — Deferred in `Astrosoft2`)

When a segment passes all 6 suitability rules, Teksage rates it (`rate_day()` in `services/predictions/muhurtha.py`) using `thara_bala` (`1..9`) and `chandra_bala` (`1..12`):
- **`Very Good`**: `thara_bala` in `{2, 6, 9}` **and** `chandra_bala` in `{3, 6, 10, 11}`
- **`Good`**: `thara_bala` in `{4, 8}` **and** `chandra_bala` in `{3, 6, 10, 11, 1, 7}`
- **`Average`**: Any other passing combination of `thara_bala` and `chandra_bala`.
