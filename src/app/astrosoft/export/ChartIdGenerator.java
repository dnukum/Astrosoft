package app.astrosoft.export;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

import app.astrosoft.beans.BirthData;
import app.astrosoft.beans.Place;

/**
 * Resolves a privacy-preserving 64-bit Chart ID for a Horoscope.
 *
 * Precedence:
 * 1. If the source .ash BirthData already carries a non-blank ChartId, return it unchanged.
 * 2. Otherwise, derive a deterministic 64-bit hex ID (16 lowercase hex chars) from SHA-256
 *    over canonical birth metadata.
 */
public final class ChartIdGenerator {

    private ChartIdGenerator() {
    }

    public static String resolve(BirthData birthData) {
        if (birthData != null && birthData.getChartId() != null && !birthData.getChartId().trim().isEmpty()) {
            return birthData.getChartId().trim();
        }
        return generateFallback(birthData);
    }

    private static String generateFallback(BirthData bd) {
        String name = (bd != null && bd.name() != null) ? bd.name().trim() : "";
        int year = (bd != null) ? bd.year() : 0;
        int month = (bd != null) ? bd.month() : 0;
        int date = (bd != null) ? bd.date() : 0;
        int hour = (bd != null) ? bd.hour() : 0;
        int minutes = (bd != null) ? bd.minutes() : 0;
        int seconds = (bd != null) ? bd.seconds() : 0;

        Place place = (bd != null) ? bd.getBirthPlace() : null;
        double lat = (place != null) ? place.latitude() : 0.0;
        double lon = (place != null) ? place.longitude() : 0.0;
        String tzId = (place != null && place.astrosoftTimeZone() != null && place.astrosoftTimeZone().id() != null)
                ? place.astrosoftTimeZone().id().trim()
                : "";
        String sex = (bd != null && bd.sex() != null) ? bd.sex().name() : "";

        String canonical = String.format(
                Locale.US,
                "%s|%04d-%02d-%02d|%02d:%02d:%02d|%.6f|%.6f|%s|%s",
                name, year, month, date, hour, minutes, seconds, lat, lon, tzId, sex
        );

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(canonical.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(16);
            for (int i = 0; i < 8; i++) {
                hex.append(String.format("%02x", hash[i] & 0xFF));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}
