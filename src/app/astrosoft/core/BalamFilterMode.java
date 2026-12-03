package app.astrosoft.core;

import java.util.EnumSet;
import app.astrosoft.consts.MuhurtaEvent;
import app.astrosoft.consts.Nakshathra;

/** Filter modes and extendable event categories for the MyMuhurta Balam Calendar. */
public enum BalamFilterMode {
    NONE("None", null, false,
        "Ascendant in Subha Hora \u00b7 Jupiter aspecting Ascendant or key Bhava"),
    PERSONAL_BALAM("Personal Balam", null, false,
        "Ascendant in Subha Hora \u00b7 Jupiter aspecting Ascendant or key Bhava"),
    BUSINESS_DECISIONS("Business Decisions",
        withBackupStars(NakshatraEventSuitability.starsFor(MuhurtaEvent.Travel)), false,
        "Ascendant, its lord & Moon strong \u00b7 Jupiter aspecting Ascendant or 10th/11th"),
    JOB_INTERVIEW("Job Interview",
        withBackupStars(NakshatraEventSuitability.starsFor(MuhurtaEvent.Travel)), false,
        "Ascendant, its lord & Moon strong \u00b7 Jupiter aspecting Ascendant or 10th"),
    FINANCIAL_INVESTMENT("Financial Investment",
        withBackupStars(NakshatraEventSuitability.starsFor(MuhurtaEvent.Travel)), false,
        "Ascendant, its lord & Moon strong \u00b7 2nd, 5th, 9th, 11th unafflicted \u00b7 Jupiter strong"),
    LEARNING_NEW_SKILL("Learning New Skill",
        withBackupStars(NakshatraEventSuitability.starsFor(MuhurtaEvent.EducationCommencement)), false,
        "4th & 5th lords conjoined or Jupiter aspecting Ascendant & 4th house"),
    VEHICLE_PURCHASE("Vehicle Purchase",
        withBackupStars(NakshatraEventSuitability.starsFor(MuhurtaEvent.VehicleBuying)), false,
        "Movable Ascendant \u00b7 Houses 1, 4, 7, 8 unafflicted \u00b7 Venus (Vahana Karaka) well placed"),
    TRAVEL("Travel",
        withBackupStars(NakshatraEventSuitability.starsFor(MuhurtaEvent.Travel)), false,
        "Houses 3, 9, 12 unafflicted \u00b7 Ascendant & Moon strong"),
    MARRIAGE("Marriage",
        withBackupStars(NakshatraEventSuitability.starsFor(MuhurtaEvent.Marriage)), false,
        "Houses 2, 5, 7, 8, 12 unafflicted \u00b7 Venus (Kalatra Karaka) well placed \u00b7 Jupiter aspecting 7th/5th"),
    HOUSE_WARMING("House Warming",
        withBackupStars(NakshatraEventSuitability.starsFor(MuhurtaEvent.HouseWarming)), false,
        "Fixed Ascendant \u00b7 Houses 1, 4, 9, 12 unafflicted \u00b7 Venus, Moon & Mars well placed"),
    CONSTRUCTION("Construction Commencement",
        withBackupStars(NakshatraEventSuitability.starsFor(MuhurtaEvent.ConstructionCommencement)), false,
        "Fixed Ascendant \u00b7 Houses 1, 4, 8, 12 unafflicted \u00b7 Mars & Venus well placed"),
    BABY_SHOWER("Baby Shower",
        withBackupStars(NakshatraEventSuitability.starsFor(MuhurtaEvent.BabyShower)), true,
        "Houses 8, 9 unafflicted \u00b7 Jupiter aspecting Ascendant or 5th/9th"),
    EAR_PIERCING("Ear Piercing",
        withBackupStars(NakshatraEventSuitability.starsFor(MuhurtaEvent.EarPiercing)), true,
        "Houses 1, 3, 8 unafflicted \u00b7 Jupiter aspecting Ascendant");

    private final String label;
    private final EnumSet<Nakshathra> allowedStars;
    private final boolean babyEvent;
    private final String chartCheckNote;

    BalamFilterMode(String label, EnumSet<Nakshathra> allowedStars, boolean babyEvent, String chartCheckNote) {
        this.label = label;
        this.allowedStars = allowedStars;
        this.babyEvent = babyEvent;
        this.chartCheckNote = chartCheckNote;
    }

    private static EnumSet<Nakshathra> withBackupStars(EnumSet<Nakshathra> base) {
        EnumSet<Nakshathra> combined = base.clone();
        combined.addAll(NakshatraEventSuitability.starsFor(MuhurtaEvent.General));
        return combined;
    }

    public boolean isEventCategory() {
        return allowedStars != null;
    }

    public EnumSet<Nakshathra> getAllowedStars() {
        return allowedStars == null ? null : allowedStars.clone();
    }

    public boolean isBabyEvent() {
        return babyEvent;
    }

    public String getChartCheckNote() {
        return chartCheckNote;
    }

    @Override
    public String toString() {
        return label;
    }
}
