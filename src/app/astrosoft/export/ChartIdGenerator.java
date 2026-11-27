package app.astrosoft.export;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.UUID;

import app.astrosoft.beans.BirthData;
import app.astrosoft.beans.Place;

/**
 * Resolves a privacy-preserving 128-bit Chart ID (canonical RFC 4122 UUID) for a Horoscope.
 *
 * Precedence:
 * 1. If the source .ash BirthData already carries a non-blank ChartId, return it unchanged.
 * 2. Otherwise, derive a deterministic 128-bit UUID (version 5 / SHA-256 derived)
 *    over canonical birth metadata for native PostgreSQL UUID storage and deduplication.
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
            // Set RFC 4122 version 5 (name-based) and variant (10xx) bits
            hash[6] = (byte) ((hash[6] & 0x0F) | 0x50);
            hash[8] = (byte) ((hash[8] & 0x3F) | 0x80);

            long msb = 0L;
            long lsb = 0L;
            for (int i = 0; i < 8; i++) {
                msb = (msb << 8) | (hash[i] & 0xFFL);
            }
            for (int i = 8; i < 16; i++) {
                lsb = (lsb << 8) | (hash[i] & 0xFFL);
            }
            return new UUID(msb, lsb).toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}
