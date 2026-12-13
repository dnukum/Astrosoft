package app.astrosoft.beans;

import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Rasi;

import java.util.Date;

/**
 * Represents a D-1 Rasi sign crossing for a planet or Ascendant.
 */
public class SignTransition {
    private final Planet body;
    private final Rasi fromRasi;
    private final Rasi toRasi;
    private final Date transitionDate;

    public SignTransition(Rasi fromRasi, Rasi toRasi, Date transitionDate) {
        this(null, fromRasi, toRasi, transitionDate);
    }

    public SignTransition(Planet body, Rasi fromRasi, Rasi toRasi, Date transitionDate) {
        this.body = body;
        this.fromRasi = fromRasi;
        this.toRasi = toRasi;
        this.transitionDate = transitionDate != null ? new Date(transitionDate.getTime()) : null;
    }

    public Planet getBody() {
        return body;
    }

    public Rasi getFromRasi() {
        return fromRasi;
    }

    public Rasi getToRasi() {
        return toRasi;
    }

    public Date getTransitionDate() {
        return transitionDate != null ? new Date(transitionDate.getTime()) : null;
    }

    public String getTransitionString() {
        return fromRasi + " -> " + toRasi;
    }
}
