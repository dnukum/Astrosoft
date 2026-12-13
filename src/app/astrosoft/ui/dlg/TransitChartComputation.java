package app.astrosoft.ui.dlg;

import app.astrosoft.beans.Place;
import app.astrosoft.beans.PlanetaryInfo;
import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Rasi;

import java.util.Collections;
import java.util.Date;
import java.util.Map;

public interface TransitChartComputation {
    PlanetaryInfo compute(Date instant, Place place);

    default Map<Planet, Date> computeSignChanges(Date instant, Place place, PlanetaryInfo planetaryInfo) {
        return Collections.emptyMap();
    }

    default Map<Planet, SignTransition> computeSignTransitions(Date instant, Place place, PlanetaryInfo planetaryInfo) {
        return Collections.emptyMap();
    }

    default SignTransition computePreviousSignTransition(Date instant, Place place, Planet planet) {
        return null;
    }

    public static class SignTransition extends app.astrosoft.beans.SignTransition {
        public SignTransition(Rasi fromRasi, Rasi toRasi, Date transitionDate) {
            super(fromRasi, toRasi, transitionDate);
        }

        public SignTransition(Planet body, Rasi fromRasi, Rasi toRasi, Date transitionDate) {
            super(body, fromRasi, toRasi, transitionDate);
        }

        public SignTransition(app.astrosoft.beans.SignTransition other) {
            super(other.getBody(), other.getFromRasi(), other.getToRasi(), other.getTransitionDate());
        }
    }
}
