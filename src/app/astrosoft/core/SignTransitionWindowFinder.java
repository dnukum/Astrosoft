package app.astrosoft.core;

import app.astrosoft.beans.HousePosition;
import app.astrosoft.beans.Place;
import app.astrosoft.beans.PlanetaryInfo;
import app.astrosoft.beans.SignTransition;
import app.astrosoft.consts.Ayanamsa;
import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Rasi;
import app.astrosoft.consts.RahuNode;
import app.astrosoft.util.AstroUtil;
import app.astrosoft.util.SwissHelper;
import app.astrosoft.util.TransitHelper;
import swisseph.SweDate;
import swisseph.SwissEph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Pure-Core solver for D-1 Rasi sign crossings and lightweight D-1 planetary previews.
 */
public final class SignTransitionWindowFinder {

    private static final double JD_UNIX_EPOCH = 2440587.5;
    private static final double MS_PER_DAY = 86_400_000.0;
    private static final long CURSOR_ADVANCE_MS = 1_000L;

    private SignTransitionWindowFinder() {
    }

    /**
     * Computes only D-1 planetary positions, retrograde directions, and house cusps for preview rendering.
     */
    public static PlanetaryInfo computeD1Preview(Date instant, Place place, Ayanamsa ayanamsa, RahuNode rahuNode) {
        if (instant == null || place == null) {
            throw new IllegalArgumentException("instant and place are required");
        }
        SwissHelper sh = createHelper(instant, ayanamsa, rahuNode);
        HousePosition housePosition = sh.calcHousePosition(place.longitude(), place.latitude());
        EnumMap<Planet, Double> positions = sh.getPlanetaryPosition();
        return new PlanetaryInfo(positions, sh.getPlanetDirection(), housePosition);
    }

    /**
     * Finds all chronological D-1 sign crossings for Ascendant and the 9 planets within [windowStart, windowEnd].
     */
    public static List<SignTransition> findTransitions(
            Date windowStart, Date windowEnd, Place place, Ayanamsa ayanamsa, RahuNode rahuNode) {
        if (windowStart == null || windowEnd == null || place == null
                || !windowEnd.after(windowStart)) {
            return Collections.emptyList();
        }

        List<SignTransition> results = new ArrayList<>();

        // 1. Ascendant crossings (per-body loop from exact crossing + 1s)
        collectBodyTransitions(Planet.Ascendant, windowStart, windowEnd, place, ayanamsa, rahuNode, results);

        // 2. Planet crossings (per-body loop handling forward and retrograde reversals)
        for (Planet p : Planet.allPlanets()) {
            collectBodyTransitions(p, windowStart, windowEnd, place, ayanamsa, rahuNode, results);
        }

        results.sort(Comparator.comparing(SignTransition::getTransitionDate)
                .thenComparingInt(t -> t.getBody() != null ? t.getBody().ordinal() : 0));
        return results;
    }

    private static void collectBodyTransitions(
            Planet body,
            Date windowStart,
            Date windowEnd,
            Place place,
            Ayanamsa ayanamsa,
            RahuNode rahuNode,
            List<SignTransition> out) {
        Date cursor = windowStart;
        int guard = 0;
        while (!cursor.after(windowEnd) && guard++ < 24) {
            double jdCursor = toJulDay(cursor);
            SwissHelper sh = createHelper(cursor, ayanamsa, rahuNode);
            SignTransition raw = solveNextForBody(sh, body, jdCursor, place);
            if (raw == null || raw.getTransitionDate() == null) {
                break;
            }
            Date exactDate = raw.getTransitionDate();
            Date roundedDate = AstroUtil.roundUpToMinute(exactDate);
            if (roundedDate.after(windowEnd)) {
                break;
            }
            if (!roundedDate.before(windowStart)) {
                out.add(new SignTransition(body, raw.getFromRasi(), raw.getToRasi(), roundedDate));
            }
            long nextMs = Math.max(cursor.getTime() + CURSOR_ADVANCE_MS, exactDate.getTime() + CURSOR_ADVANCE_MS);
            cursor = new Date(nextMs);
        }
    }

    private static SignTransition solveNextForBody(SwissHelper sh, Planet body, double jdNow, Place place) {
        if (body == Planet.Ascendant) {
            double[] ac = new double[10];
            double[] housePos = new double[13];
            sh.getSwissEph().swe_houses(jdNow, SwissHelper.HOUSE_FLAG, place.latitude(), place.longitude(),
                    SwissHelper.HOUSE_SYSTEM, housePos, ac);
            return getAscendantSignTransition(sh.getSwissEph(), housePos[1], jdNow, place.latitude(), place.longitude());
        }
        EnumMap<Planet, Double> positions = sh.getPlanetaryPosition();
        Double pos = positions.get(body);
        return pos != null ? getSignTransition(sh, body, pos, jdNow) : null;
    }

    /**
     * Computes the next D-1 sign transition for Ascendant and each planet after {@code instant}.
     */
    public static Map<Planet, SignTransition> findNextTransitions(
            Date instant, Place place, PlanetaryInfo planetaryInfo, Ayanamsa ayanamsa, RahuNode rahuNode) {
        if (instant == null || place == null) {
            return Collections.emptyMap();
        }
        double jdNow = toJulDay(instant);
        SwissHelper sh = createHelper(instant, ayanamsa, rahuNode);
        EnumMap<Planet, Double> positions = (planetaryInfo != null && planetaryInfo.getPlanetPosition() != null)
                ? planetaryInfo.getPlanetPosition()
                : sh.getPlanetaryPosition();

        Map<Planet, SignTransition> transitions = new EnumMap<>(Planet.class);

        Double ascPos = positions.get(Planet.Ascendant);
        if (ascPos == null) {
            double[] ac = new double[10];
            double[] housePos = new double[13];
            sh.getSwissEph().swe_houses(jdNow, SwissHelper.HOUSE_FLAG, place.latitude(), place.longitude(),
                    SwissHelper.HOUSE_SYSTEM, housePos, ac);
            ascPos = housePos[1];
        }
        if (ascPos != null) {
            SignTransition ascTrans = getAscendantSignTransition(
                    sh.getSwissEph(), ascPos, jdNow, place.latitude(), place.longitude());
            if (ascTrans != null) {
                transitions.put(Planet.Ascendant, ascTrans);
            }
        }

        for (Planet p : Planet.allPlanets()) {
            Double pos = positions.get(p);
            if (pos != null) {
                SignTransition trans = getSignTransition(sh, p, pos, jdNow);
                if (trans != null) {
                    transitions.put(p, trans);
                }
            }
        }
        return transitions;
    }

    /**
     * Computes the most recent prior D-1 sign transition for {@code planet} before {@code instant}.
     */
    public static SignTransition findPreviousSignTransition(
            Date instant, Place place, Planet planet, Ayanamsa ayanamsa, RahuNode rahuNode) {
        if (instant == null || place == null || planet == null) {
            return null;
        }
        double jdNow = toJulDay(instant);
        SwissHelper sh = createHelper(instant, ayanamsa, rahuNode);

        if (planet == Planet.Ascendant) {
            return getPreviousAscendantSignTransition(
                    sh.getSwissEph(), jdNow, place.latitude(), place.longitude(), instant);
        }

        if (planet == Planet.Ketu) {
            SignTransition rahuPrev = findPreviousSignTransition(instant, place, Planet.Rahu, ayanamsa, rahuNode);
            if (rahuPrev != null && rahuPrev.getTransitionDate() != null) {
                SwissHelper shPrev = createHelper(rahuPrev.getTransitionDate(), ayanamsa, rahuNode);
                Double ketuPos = shPrev.getPlanetaryPosition().get(Planet.Ketu);
                if (ketuPos != null) {
                    Rasi ketuTo = Rasi.ofDeg(ketuPos);
                    Rasi ketuFrom = rahuPrev.getToRasi().equals(rahuPrev.getFromRasi().previous())
                            ? ketuTo.next()
                            : ketuTo.previous();
                    return new SignTransition(Planet.Ketu, ketuFrom, ketuTo, rahuPrev.getTransitionDate());
                }
            }
            return null;
        }

        Map<Planet, Double> positions = sh.getPlanetaryPosition();
        Double pos = positions.get(planet);
        return pos != null ? getPreviousPlanetSignTransition(sh, planet, pos, jdNow, instant, ayanamsa, rahuNode) : null;
    }

    private static SwissHelper createHelper(Date instant, Ayanamsa ayanamsa, RahuNode rahuNode) {
        SwissHelper sh = new SwissHelper(new SweDate(toJulDay(instant)));
        if (ayanamsa != null) {
            sh.setAyanamsa(ayanamsa);
        }
        if (rahuNode != null) {
            sh.setRahuNode(rahuNode);
        }
        return sh;
    }

    private static SignTransition getAscendantSignTransition(
            SwissEph sw, double ascPos, double jdNow, double lat, double lon) {
        Rasi currentRasi = Rasi.ofDeg(ascPos);
        Rasi nextRasi = currentRasi.next();
        double boundary = (currentRasi.ordinal() + 1) * 30.0;
        double degToTravel = boundary - ascPos;
        if (degToTravel <= 0.0001) {
            degToTravel += 30.0;
        }

        double low = jdNow;
        double high = jdNow + 0.15;
        double[] ac = new double[10];
        double[] positions = new double[13];

        for (int i = 0; i < 25; i++) {
            double mid = (low + high) / 2.0;
            sw.swe_houses(mid, SwissHelper.HOUSE_FLAG, lat, lon, SwissHelper.HOUSE_SYSTEM, positions, ac);
            double midDeg = positions[1];
            double moved = (midDeg - ascPos + 360.0) % 360.0;
            if (moved < degToTravel) {
                low = mid;
            } else {
                high = mid;
            }
        }
        double targetJd = (low + high) / 2.0;
        return new SignTransition(Planet.Ascendant, currentRasi, nextRasi, SweDate.getDate(targetJd));
    }

    private static SignTransition getSignTransition(SwissHelper sh, Planet p, double pos, double jdNow) {
        if (p == Planet.Ketu) {
            double rahuPos = (pos + 180.0) % 360.0;
            SignTransition rahuTrans = getSignTransition(sh, Planet.Rahu, rahuPos, jdNow);
            if (rahuTrans != null) {
                Rasi ketuFrom = Rasi.ofDeg(pos);
                Rasi ketuTo = rahuTrans.getToRasi().equals(rahuTrans.getFromRasi().previous())
                        ? ketuFrom.previous()
                        : ketuFrom.next();
                return new SignTransition(Planet.Ketu, ketuFrom, ketuTo, rahuTrans.getTransitionDate());
            }
            return null;
        }

        Rasi currentRasi = Rasi.ofDeg(pos);
        double nextForward = ((currentRasi.ordinal() + 1) * 30.0) % 360.0;
        double nextBackward = (currentRasi.ordinal() * 30.0) % 360.0;

        TransitHelper th = sh.getTransitHelper(p);
        double searchJd = jdNow + 0.0001;
        double tFwd = th.getTransit(nextForward, searchJd);
        double tBwd = th.getTransit(nextBackward, searchJd);

        double targetJd = -1;
        Rasi targetRasi = null;
        if (tFwd > jdNow && tBwd > jdNow) {
            if (tFwd < tBwd) {
                targetJd = tFwd;
                targetRasi = currentRasi.next();
            } else {
                targetJd = tBwd;
                targetRasi = currentRasi.previous();
            }
        } else if (tFwd > jdNow) {
            targetJd = tFwd;
            targetRasi = currentRasi.next();
        } else if (tBwd > jdNow) {
            targetJd = tBwd;
            targetRasi = currentRasi.previous();
        }

        if (targetJd > 0 && targetRasi != null) {
            return new SignTransition(p, currentRasi, targetRasi, SweDate.getDate(targetJd));
        }
        return null;
    }

    private static SignTransition getPreviousAscendantSignTransition(
            SwissEph sw, double jdNow, double lat, double lon, Date instant) {
        double searchJd = jdNow - 0.0005;
        double[] ac = new double[10];
        double[] positions = new double[13];

        for (int attempt = 0; attempt < 3; attempt++) {
            sw.swe_houses(searchJd, SwissHelper.HOUSE_FLAG, lat, lon, SwissHelper.HOUSE_SYSTEM, positions, ac);
            double curAsc = positions[1];
            Rasi currentRasi = Rasi.ofDeg(curAsc);
            double boundary = currentRasi.ordinal() * 30.0;

            double degTraveled = (curAsc - boundary + 360.0) % 360.0;
            if (degTraveled <= 0.0001) {
                degTraveled += 30.0;
            }

            double high = searchJd;
            double low = searchJd - 0.20;

            for (int i = 0; i < 25; i++) {
                double mid = (low + high) / 2.0;
                sw.swe_houses(mid, SwissHelper.HOUSE_FLAG, lat, lon, SwissHelper.HOUSE_SYSTEM, positions, ac);
                double midDeg = positions[1];
                double moved = (curAsc - midDeg + 360.0) % 360.0;
                if (moved < degTraveled) {
                    high = mid;
                } else {
                    low = mid;
                }
            }
            double targetJd = (low + high) / 2.0;
            Date transDate = SweDate.getDate(targetJd);
            Date rounded = AstroUtil.roundUpToMinute(transDate);
            if (rounded.getTime() < instant.getTime()) {
                return new SignTransition(Planet.Ascendant, currentRasi.previous(), currentRasi, transDate);
            }
            searchJd = targetJd - 0.005;
        }
        return null;
    }

    private static SignTransition getPreviousPlanetSignTransition(
            SwissHelper sh, Planet p, double pos, double jdNow, Date instant, Ayanamsa ayanamsa, RahuNode rahuNode) {
        TransitHelper th = sh.getTransitHelper(p);
        double searchJd = jdNow - 0.0005;

        for (int attempt = 0; attempt < 3; attempt++) {
            SwissHelper shAtSearch = new SwissHelper(new SweDate(searchJd));
            if (ayanamsa != null) {
                shAtSearch.setAyanamsa(ayanamsa);
            }
            if (rahuNode != null) {
                shAtSearch.setRahuNode(rahuNode);
            }
            Map<Planet, Double> curPositions = shAtSearch.getPlanetaryPosition();
            Double curPos = curPositions.get(p);
            if (curPos == null) {
                curPos = pos;
            }

            Rasi currentRasi = Rasi.ofDeg(curPos);
            double lowerBoundary = (currentRasi.ordinal() * 30.0) % 360.0;
            double upperBoundary = ((currentRasi.ordinal() + 1) * 30.0) % 360.0;

            double tLow = th.getTransit(lowerBoundary, searchJd, true);
            double tHigh = th.getTransit(upperBoundary, searchJd, true);

            double targetJd = -1;
            Rasi fromRasi = null;
            Rasi toRasi = null;

            if (tLow < searchJd && tHigh < searchJd) {
                if (tLow > tHigh) {
                    targetJd = tLow;
                    fromRasi = currentRasi.previous();
                    toRasi = currentRasi;
                } else {
                    targetJd = tHigh;
                    fromRasi = currentRasi.next();
                    toRasi = currentRasi;
                }
            } else if (tLow < searchJd) {
                targetJd = tLow;
                fromRasi = currentRasi.previous();
                toRasi = currentRasi;
            } else if (tHigh < searchJd) {
                targetJd = tHigh;
                fromRasi = currentRasi.next();
                toRasi = currentRasi;
            }

            if (targetJd > 0 && fromRasi != null && toRasi != null) {
                Date transDate = SweDate.getDate(targetJd);
                Date rounded = AstroUtil.roundUpToMinute(transDate);
                if (rounded.getTime() < instant.getTime()) {
                    return new SignTransition(p, fromRasi, toRasi, transDate);
                }
                searchJd = targetJd - 0.005;
            } else {
                break;
            }
        }
        return null;
    }

    private static double toJulDay(Date date) {
        return date.getTime() / MS_PER_DAY + JD_UNIX_EPOCH;
    }
}
