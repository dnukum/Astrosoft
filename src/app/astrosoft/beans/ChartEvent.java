package app.astrosoft.beans;

/**
 * Dated life event record for Phase 1+ astrological research.
 */
public record ChartEvent(String type, String date, String precision, String description) {

    public ChartEvent {
        if (type == null || type.trim().isEmpty()) {
            type = "Event";
        } else {
            type = type.trim();
        }
        if (precision == null || precision.trim().isEmpty()) {
            precision = "day";
        } else {
            precision = precision.trim();
        }
        if (date == null) {
            date = "";
        } else {
            date = date.trim();
        }
        if (description == null) {
            description = "";
        } else {
            description = description.trim();
        }
    }
}
