package app.astrosoft.ui.dlg;

import app.astrosoft.beans.BirthData;
import app.astrosoft.beans.Place;
import app.astrosoft.beans.PlanetaryInfo;
import app.astrosoft.consts.Planet;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.SignTransitionWindowFinder;

import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.EnumMap;
import java.util.GregorianCalendar;
import java.util.Map;

public class DefaultTransitChartComputation implements TransitChartComputation {
    @Override
    public PlanetaryInfo compute(Date instant, Place place) {
        if (instant == null) {
            throw new IllegalArgumentException("instant is required");
        }
        if (place == null) {
            throw new IllegalArgumentException("place is required");
        }
        Calendar cal = new GregorianCalendar(place.astrosoftTimeZone().getTimeZone());
        cal.setTime(instant);
        BirthData birthData = new BirthData("Transit", cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.YEAR), cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), cal.get(Calendar.SECOND), place);
        Horoscope horoscope = new Horoscope(birthData);
        return horoscope.getPlanetaryInfo();
    }

    @Override
    public Map<Planet, Date> computeSignChanges(Date instant, Place place, PlanetaryInfo planetaryInfo) {
        Map<Planet, SignTransition> transitions = computeSignTransitions(instant, place, planetaryInfo);
        Map<Planet, Date> changes = new EnumMap<>(Planet.class);
        for (Map.Entry<Planet, SignTransition> entry : transitions.entrySet()) {
            if (entry.getValue() != null && entry.getValue().getTransitionDate() != null) {
                changes.put(entry.getKey(), entry.getValue().getTransitionDate());
            }
        }
        return changes;
    }

    @Override
    public Map<Planet, SignTransition> computeSignTransitions(Date instant, Place place, PlanetaryInfo planetaryInfo) {
        Map<Planet, app.astrosoft.beans.SignTransition> coreMap =
                SignTransitionWindowFinder.findNextTransitions(instant, place, planetaryInfo, null, null);
        if (coreMap.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Planet, SignTransition> result = new EnumMap<>(Planet.class);
        for (Map.Entry<Planet, app.astrosoft.beans.SignTransition> entry : coreMap.entrySet()) {
            if (entry.getValue() != null) {
                result.put(entry.getKey(), new SignTransition(entry.getValue()));
            }
        }
        return result;
    }

    @Override
    public SignTransition computePreviousSignTransition(Date instant, Place place, Planet planet) {
        app.astrosoft.beans.SignTransition prev =
                SignTransitionWindowFinder.findPreviousSignTransition(instant, place, planet, null, null);
        return prev != null ? new SignTransition(prev) : null;
    }
}
