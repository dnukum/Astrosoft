package app.astrosoft.core;

import java.text.SimpleDateFormat;
import java.util.*;

import app.astrosoft.beans.BalamRowBean;
import app.astrosoft.beans.BalamWindowDetails.SubhaHoraSlice;
import app.astrosoft.beans.MuhurtaProfile;
import app.astrosoft.beans.Place;
import app.astrosoft.beans.TaraBalamResult;
import app.astrosoft.consts.AmirthathiYoga;
import app.astrosoft.consts.Nakshathra;
import app.astrosoft.consts.Paksha;
import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Rasi;
import app.astrosoft.consts.Thithi;
import app.astrosoft.consts.WeekDay;
import app.astrosoft.core.MuhurtaWindowsCalculator.Window;

/** Pure Core evaluator for atomic Subha Hora slicing and Event Category rules (zero UI imports). */
public final class BalamSliceEvaluator {

    private static final long MIN_SLICE_MS = 60_000L;
    private static final Planet[] HORA_LORDS = {
        Planet.Sun, Planet.Venus, Planet.Mercury, Planet.Moon,
        Planet.Saturn, Planet.Jupiter, Planet.Mars
    };
    private static final int[] VARA_HORA_OFFSET = { 0, 3, 6, 2, 5, 1, 4 };

    private BalamSliceEvaluator() {}

    public static Place compatiblePlace(TimeZone tz, Place place) {
        if (tz == null || place == null || place.astrosoftTimeZone() == null) {
            return null;
        }
        TimeZone placeTz = place.astrosoftTimeZone().getTimeZone();
        return placeTz != null && tz.hasSameRules(placeTz) ? place : null;
    }

    public static boolean isPresent(MuhurtaProfile profile) {
        return profile != null && profile.getNakshathra() != null && profile.getRasi() != null;
    }

    public static boolean isGeneralBalamAccepted(BalamRowBean row, MuhurtaProfile profile) {
        if (!isPresent(profile)) {
            return true;
        }
        int tara = MyMuhurta.getTaraBalamResult(profile.getNakshathra(), row.getTransitNakshathra()).getTara().getNumber();
        if (tara == 7) {
            return false;
        }
        int chandra = MyMuhurta.getChandraBalamResult(profile.getRasi(), row.getTransitRasi()).getHouse().getHouseNumber();
        return chandra != 8;
    }

    private static boolean isEventBalamAccepted(BalamRowBean row, MuhurtaProfile profile) {
        if (!isPresent(profile)) {
            return true;
        }
        TaraBalamResult tr = MyMuhurta.getTaraBalamResult(profile.getNakshathra(), row.getTransitNakshathra());
        int tara = tr.getTara().getNumber();
        if (tara == 7 || (tara == 3 && tr.getParyaya() != 3)) {
            return false;
        }
        int chandra = MyMuhurta.getChandraBalamResult(profile.getRasi(), row.getTransitRasi()).getHouse().getHouseNumber();
        return chandra != 8;
    }

    private static void collectProfileBalamFailures(BalamRowBean row, MuhurtaProfile profile, boolean checkTara3, boolean allowThirdParyayaTara3, List<String> out) {
        if (!isPresent(profile)) {
            return;
        }
        TaraBalamResult tr = MyMuhurta.getTaraBalamResult(profile.getNakshathra(), row.getTransitNakshathra());
        int tara = tr.getTara().getNumber();
        if (tara == 7) {
            addUnique(out, "Tara 7");
        } else if (checkTara3 && tara == 3 && (!allowThirdParyayaTara3 || tr.getParyaya() != 3)) {
            addUnique(out, "Tara 3");
        }
        int chandra = MyMuhurta.getChandraBalamResult(profile.getRasi(), row.getTransitRasi()).getHouse().getHouseNumber();
        if (chandra == 8) {
            addUnique(out, "Chandra 8");
        }
    }

    private static void addUnique(List<String> list, String value) {
        if (!list.contains(value)) {
            list.add(value);
        }
    }

    /** Evaluates row-level Nakshatra and Personal Balam checks, returning any failure reasons. */
    public static List<String> evaluateRowReasons(BalamRowBean row, MuhurtaProfile primary, MuhurtaProfile partner, BalamFilterMode mode) {
        List<String> reasons = new ArrayList<>();
        if (mode == null || mode == BalamFilterMode.NONE) {
            return reasons;
        }
        boolean hasP1 = isPresent(primary);
        boolean hasP2 = isPresent(partner);
        if (mode == BalamFilterMode.PERSONAL_BALAM) {
            collectProfileBalamFailures(row, primary, false, false, reasons);
            collectProfileBalamFailures(row, partner, false, false, reasons);
            return reasons;
        }
        EnumSet<Nakshathra> allowed = mode.getAllowedStars();
        if (allowed != null && !allowed.contains(row.getTransitNakshathra())) {
            reasons.add("Star (" + row.getTransitNakshathra() + ")");
        }
        boolean balamPasses;
        if (hasP1 && hasP2) {
            balamPasses = isEventBalamAccepted(row, primary) || isEventBalamAccepted(row, partner);
        } else if (hasP1) {
            balamPasses = isEventBalamAccepted(row, primary);
        } else if (hasP2) {
            balamPasses = isEventBalamAccepted(row, partner);
        } else {
            balamPasses = true;
        }
        if (!balamPasses) {
            collectProfileBalamFailures(row, primary, true, true, reasons);
            collectProfileBalamFailures(row, partner, true, true, reasons);
        }
        return reasons;
    }

    public static boolean isRowBalamAndStarSuitable(BalamRowBean row, MuhurtaProfile primary, MuhurtaProfile partner, BalamFilterMode mode) {
        return evaluateRowReasons(row, primary, partner, mode).isEmpty();
    }

    private static final class RawPiece {
        final long start, end;
        final boolean partial;
        final String rahuYamaReason;
        final WeekDay vara;
        final Paksha paksha;
        final Thithi thithi;
        final AmirthathiYoga amirthathiYoga;
        final boolean afterNoon;
        final List<PanchangaWindowEngine.Segment> segments;
        final List<String> reasons;

        RawPiece(long start, long end, boolean partial, String rahuYamaReason,
                 WeekDay vara, Paksha paksha, Thithi thithi, AmirthathiYoga amirthathiYoga,
                 boolean afterNoon, List<PanchangaWindowEngine.Segment> segments, List<String> reasons) {
            this.start = start;
            this.end = end;
            this.partial = partial;
            this.rahuYamaReason = rahuYamaReason;
            this.vara = vara;
            this.paksha = paksha;
            this.thithi = thithi;
            this.amirthathiYoga = amirthathiYoga;
            this.afterNoon = afterNoon;
            this.segments = segments;
            this.reasons = reasons;
        }
    }

    /** Injectable Core slicing & rule evaluator for unit tests and MyMuhurta/BalamCalendarModel. */
    public static List<SubhaHoraSlice> evaluateSlices(
            List<Window> subhaHoras,
            List<Window> rahuYamaWindows,
            List<PanchangaWindowEngine.Segment> segments,
            BalamRowBean row,
            TimeZone tz,
            SunriseVara sunriseVara,
            MuhurtaProfile primary,
            MuhurtaProfile partner,
            BalamFilterMode mode) {
        return evaluateSlices(subhaHoras, rahuYamaWindows, segments, row, tz, sunriseVara,
            null, primary, partner, mode);
    }

    /** Injectable Core slicing & rule evaluator with optional Place for planetary Hora sunset bounds. */
    public static List<SubhaHoraSlice> evaluateSlices(
            List<Window> subhaHoras,
            List<Window> rahuYamaWindows,
            List<PanchangaWindowEngine.Segment> segments,
            BalamRowBean row,
            TimeZone tz,
            SunriseVara sunriseVara,
            Place place,
            MuhurtaProfile primary,
            MuhurtaProfile partner,
            BalamFilterMode mode) {
        if (subhaHoras == null || subhaHoras.isEmpty() || row == null || tz == null) {
            return Collections.emptyList();
        }
        BalamFilterMode effectiveMode = mode != null ? mode : BalamFilterMode.NONE;
        List<String> rowReasons = evaluateRowReasons(row, primary, partner, effectiveMode);
        Nakshathra rowNak = row.getTransitNakshathra();
        Map<Long, Long> sunsetCache = new HashMap<>();
        List<SubhaHoraSlice> result = new ArrayList<>();

        for (Window hora : subhaHoras) {
            if (hora == null || !"Subha Hora".equals(hora.kind) || hora.end <= hora.start) {
                continue;
            }
            List<RawPiece> rahuSplit = splitByRahuYama(hora, rahuYamaWindows);
            List<RawPiece> atomicPieces = new ArrayList<>();
            for (RawPiece rp : rahuSplit) {
                List<RawPiece> segSplit = splitBySegments(rp, segments, rowNak, tz, sunriseVara, effectiveMode, rowReasons);
                atomicPieces.addAll(segSplit);
            }
            List<RawPiece> merged = mergeAdjacentPieces(atomicPieces);
            for (RawPiece mp : merged) {
                long effStart = mp.start;
                if (effStart % 1000L != 0L) {
                    long ceiled = ((effStart + 999L) / 1000L) * 1000L;
                    if (ceiled < mp.end) {
                        effStart = ceiled;
                    }
                }
                long origLen = hora.end - hora.start;
                long minRequired = origLen >= MIN_SLICE_MS ? MIN_SLICE_MS : 1L;
                if (mp.end - effStart < minRequired) {
                    continue;
                }
                boolean suitable = mp.reasons.isEmpty();
                String nityaYogaDisplay = buildTransitionDisplay(mp.segments, tz, seg -> seg.yoga != null ? seg.yoga.toString() : "");
                String karanaDisplay = buildTransitionDisplay(mp.segments, tz, seg -> seg.karana != null ? seg.karana.toString() : "");
                String civilDateDisplay = buildCivilDateDisplay(mp.segments, effStart, mp.end, tz);
                String horaLordDisplay = buildHoraLordDisplay(effStart, mp.end, tz, sunriseVara, place, sunsetCache);
                result.add(new SubhaHoraSlice(
                    effStart, mp.end, hora.partial, suitable, mp.reasons,
                    mp.vara, mp.paksha, mp.thithi, mp.amirthathiYoga,
                    nityaYogaDisplay, karanaDisplay, civilDateDisplay, horaLordDisplay));
            }
        }
        return result;
    }

    private static List<RawPiece> splitByRahuYama(Window hora, List<Window> rahuYamaWindows) {
        if (rahuYamaWindows == null || rahuYamaWindows.isEmpty()) {
            return Collections.singletonList(new RawPiece(hora.start, hora.end, hora.partial, null,
                null, null, null, null, false, Collections.emptyList(), Collections.emptyList()));
        }
        TreeSet<Long> cuts = new TreeSet<>();
        cuts.add(hora.start);
        cuts.add(hora.end);
        for (Window rw : rahuYamaWindows) {
            if (rw != null && rw.end > hora.start && rw.start < hora.end) {
                cuts.add(Math.max(hora.start, rw.start));
                cuts.add(Math.min(hora.end, rw.end));
            }
        }
        List<RawPiece> out = new ArrayList<>();
        Long prev = null;
        for (Long cur : cuts) {
            if (prev != null && cur > prev) {
                String ryReason = null;
                for (Window rw : rahuYamaWindows) {
                    if (rw != null && rw.start < cur && rw.end > prev) {
                        ryReason = rw.kind;
                        break;
                    }
                }
                out.add(new RawPiece(prev, cur, hora.partial, ryReason,
                    null, null, null, null, false, Collections.emptyList(), Collections.emptyList()));
            }
            prev = cur;
        }
        return out;
    }

    private static List<RawPiece> splitBySegments(
            RawPiece rp,
            List<PanchangaWindowEngine.Segment> segments,
            Nakshathra rowNak,
            TimeZone tz,
            SunriseVara sunriseVara,
            BalamFilterMode mode,
            List<String> rowReasons) {
        List<RawPiece> out = new ArrayList<>();
        if (segments == null || segments.isEmpty()) {
            return out;
        }
        for (PanchangaWindowEngine.Segment seg : segments) {
            long sStart = Math.max(rp.start, seg.start.getTime());
            long sEnd = Math.min(rp.end, seg.end.getTime());
            if (sEnd <= sStart) {
                continue;
            }
            List<Long> subBounds = new ArrayList<>();
            subBounds.add(sStart);
            if (mode.isBabyEvent()) {
                addNoonBoundaries(sStart, sEnd, tz, subBounds);
            }
            subBounds.add(sEnd);

            for (int i = 0; i < subBounds.size() - 1; i++) {
                long a = subBounds.get(i);
                long b = subBounds.get(i + 1);
                if (b <= a) {
                    continue;
                }
                Nakshathra effectiveNak = rowNak != null ? rowNak : seg.nak;
                AmirthathiYoga amirtha = AmirthathiYoga.ofWeekdayAndNakshatra(seg.vara, effectiveNak, false).getFirst();
                boolean afterNoon = mode.isBabyEvent() && isAfterNoonOrPreSunrise(a, b, tz, sunriseVara);
                List<String> reasons = buildReasons(rp.rahuYamaReason, seg, amirtha, afterNoon, mode, rowReasons);
                out.add(new RawPiece(a, b, rp.partial, rp.rahuYamaReason,
                    seg.vara, seg.paksha, seg.thithi, amirtha, afterNoon,
                    Collections.singletonList(seg), reasons));
            }
        }
        return out;
    }

    private static void addNoonBoundaries(long start, long end, TimeZone tz, List<Long> bounds) {
        Calendar cal = Calendar.getInstance(tz);
        cal.setTimeInMillis(start);
        cal.set(Calendar.HOUR_OF_DAY, 12);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long noon = cal.getTimeInMillis();
        if (noon <= start) {
            cal.add(Calendar.DAY_OF_MONTH, 1);
            noon = cal.getTimeInMillis();
        }
        while (noon < end) {
            if (noon > start) {
                bounds.add(noon);
            }
            cal.add(Calendar.DAY_OF_MONTH, 1);
            noon = cal.getTimeInMillis();
        }
    }

    private static boolean isAfterNoonOrPreSunrise(long start, long end, TimeZone tz, SunriseVara sunriseVara) {
        Calendar cal = Calendar.getInstance(tz);
        cal.setTimeInMillis(start);
        cal.set(Calendar.HOUR_OF_DAY, 12);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long noon = cal.getTimeInMillis();
        long sunrise;
        if (sunriseVara != null) {
            sunrise = sunriseVara.sunriseAt(start);
        } else {
            Calendar riseCal = (Calendar) cal.clone();
            riseCal.set(Calendar.HOUR_OF_DAY, 6);
            sunrise = riseCal.getTimeInMillis();
        }
        return !(start >= sunrise && end <= noon);
    }

    private static List<String> buildReasons(
            String rahuYamaReason,
            PanchangaWindowEngine.Segment seg,
            AmirthathiYoga amirtha,
            boolean afterNoon,
            BalamFilterMode mode,
            List<String> rowReasons) {
        List<String> reasons = new ArrayList<>();
        if (mode == BalamFilterMode.NONE) {
            return reasons;
        }
        if (mode == BalamFilterMode.PERSONAL_BALAM) {
            reasons.addAll(rowReasons);
            return reasons;
        }
        if (rahuYamaReason != null) {
            reasons.add(rahuYamaReason);
        }
        if (seg.vara == WeekDay.Tuesday || seg.vara == WeekDay.Saturday) {
            reasons.add(seg.vara.toString());
        }
        if (seg.thithi == Thithi.Pournami || seg.isWarning()) {
            reasons.add(seg.paksha + " " + seg.thithi);
        }
        if (mode.isBabyEvent()) {
            if (seg.paksha == Paksha.Krishna) {
                reasons.add("Waning Moon (Krishna Paksha)");
            }
            if (afterNoon) {
                reasons.add("After Noon");
            }
        }
        if (amirtha != AmirthathiYoga.Amirtha && amirtha != AmirthathiYoga.Siddha) {
            reasons.add(amirtha.toString());
        }
        for (String rr : rowReasons) {
            addUnique(reasons, rr);
        }
        return reasons;
    }

    private static List<RawPiece> mergeAdjacentPieces(List<RawPiece> pieces) {
        if (pieces.size() <= 1) {
            return pieces;
        }
        List<RawPiece> merged = new ArrayList<>();
        RawPiece cur = pieces.get(0);
        for (int i = 1; i < pieces.size(); i++) {
            RawPiece next = pieces.get(i);
            boolean canMerge = cur.end == next.start
                && Objects.equals(cur.rahuYamaReason, next.rahuYamaReason)
                && cur.vara == next.vara
                && cur.paksha == next.paksha
                && cur.thithi == next.thithi
                && cur.amirthathiYoga == next.amirthathiYoga
                && cur.afterNoon == next.afterNoon
                && cur.reasons.equals(next.reasons);
            if (canMerge) {
                List<PanchangaWindowEngine.Segment> combinedSegs = new ArrayList<>(cur.segments);
                combinedSegs.addAll(next.segments);
                cur = new RawPiece(cur.start, next.end, cur.partial, cur.rahuYamaReason,
                    cur.vara, cur.paksha, cur.thithi, cur.amirthathiYoga,
                    cur.afterNoon, combinedSegs, cur.reasons);
            } else {
                merged.add(cur);
                cur = next;
            }
        }
        merged.add(cur);
        return merged;
    }

    private interface SegFieldExtractor {
        String get(PanchangaWindowEngine.Segment seg);
    }

    private static String buildTransitionDisplay(List<PanchangaWindowEngine.Segment> segments, TimeZone tz, SegFieldExtractor extractor) {
        if (segments == null || segments.isEmpty()) {
            return "";
        }
        SimpleDateFormat tf = new SimpleDateFormat("hh:mm a", Locale.ENGLISH);
        tf.setTimeZone(tz);
        StringBuilder sb = new StringBuilder();
        String prev = null;
        for (PanchangaWindowEngine.Segment seg : segments) {
            String val = extractor.get(seg);
            if (val != null && !val.isEmpty() && !val.equals(prev)) {
                if (sb.length() > 0) {
                    sb.append(" \u2192 (").append(tf.format(seg.start)).append(") ");
                }
                sb.append(val);
                prev = val;
            }
        }
        return sb.toString();
    }

    private static String buildCivilDateDisplay(List<PanchangaWindowEngine.Segment> segments, long startMs, long endMs, TimeZone tz) {
        SimpleDateFormat df = new SimpleDateFormat("EEE, dd MMM yyyy", Locale.ENGLISH);
        df.setTimeZone(tz);
        if (segments == null || segments.isEmpty()) {
            return df.format(new Date(startMs));
        }
        StringBuilder sb = new StringBuilder();
        String prev = null;
        for (PanchangaWindowEngine.Segment seg : segments) {
            long segStart = Math.max(startMs, seg.start.getTime());
            if (segStart >= endMs) {
                continue;
            }
            String dayStr = df.format(new Date(segStart));
            if (!dayStr.equals(prev)) {
                if (sb.length() > 0) {
                    sb.append(" \u2192 ");
                }
                sb.append(dayStr);
                prev = dayStr;
            }
        }
        return sb.length() > 0 ? sb.toString() : df.format(new Date(startMs));
    }

    public static String buildHoraLordDisplay(long startMs, long endMs, TimeZone tz,
            SunriseVara sunriseVara, Place place, Map<Long, Long> sunsetCache) {
        if (sunriseVara == null || tz == null || endMs <= startMs) {
            return "";
        }
        SimpleDateFormat tf = new SimpleDateFormat("hh:mm a", Locale.ENGLISH);
        tf.setTimeZone(tz);
        StringBuilder sb = new StringBuilder();
        Planet prevLord = null;
        long cursor = startMs;
        while (cursor < endMs) {
            long riseToday = sunriseVara.sunriseAt(cursor);
            long solarRise = riseToday;
            if (cursor < riseToday) {
                Calendar prevCal = Calendar.getInstance(tz);
                prevCal.setTimeInMillis(riseToday);
                prevCal.add(Calendar.DATE, -1);
                solarRise = sunriseVara.sunriseAt(prevCal.getTimeInMillis());
            }
            long nextRise = sunriseVara.nextSunrise(solarRise);
            if (nextRise <= solarRise || cursor < solarRise) {
                break;
            }
            long solarSet = computeSunset(solarRise, nextRise, tz, place, sunsetCache);
            WeekDay vara = sunriseVara.weekdayAt(solarRise);
            long hEnd = nextRise;
            int horaIdx = 23;
            if (cursor < solarSet) {
                long dayLen = solarSet - solarRise;
                for (int h = 0; h < 12; h++) {
                    long b = (h == 11) ? solarSet : solarRise + Math.round(dayLen * (h + 1) / 12.0);
                    if (cursor < b) {
                        horaIdx = h;
                        hEnd = b;
                        break;
                    }
                }
            } else {
                long nightLen = nextRise - solarSet;
                for (int h = 0; h < 12; h++) {
                    long b = (h == 11) ? nextRise : solarSet + Math.round(nightLen * (h + 1) / 12.0);
                    if (cursor < b) {
                        horaIdx = 12 + h;
                        hEnd = b;
                        break;
                    }
                }
            }
            Planet lord = HORA_LORDS[(VARA_HORA_OFFSET[vara.ordinal()] + horaIdx) % 7];
            if (prevLord == null) {
                sb.append(lord.toString());
            } else if (lord != prevLord) {
                sb.append(" \u2192 (").append(tf.format(new Date(cursor))).append(") ").append(lord.toString());
            }
            prevLord = lord;
            cursor = Math.max(hEnd, cursor + 1L);
        }
        return sb.toString();
    }

    private static long computeSunset(long solarRise, long nextRise, TimeZone tz,
            Place place, Map<Long, Long> sunsetCache) {
        if (sunsetCache != null) {
            Long cached = sunsetCache.get(solarRise);
            if (cached != null) {
                return cached;
            }
        }
        long set = solarRise + (nextRise - solarRise) / 2L;
        if (place != null) {
            try {
                Calendar riseCal = Calendar.getInstance(tz);
                riseCal.setTimeInMillis(solarRise);
                long computed = MuhurtaWindowsCalculator.computeSolarInstant(riseCal, place, false);
                if (computed > solarRise && computed < nextRise) {
                    set = computed;
                }
            } catch (Exception ignored) {
            }
        }
        if (sunsetCache != null) {
            sunsetCache.put(solarRise, set);
        }
        return set;
    }
}
