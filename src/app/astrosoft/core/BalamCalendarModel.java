package app.astrosoft.core;

import java.text.SimpleDateFormat;
import java.util.*;

import app.astrosoft.beans.BalamDateCell;
import app.astrosoft.beans.BalamMatchCell;
import app.astrosoft.beans.BalamRowBean;
import app.astrosoft.beans.BalamWindowDetails.SubhaHoraSlice;
import app.astrosoft.beans.ChandraBalamResult;
import app.astrosoft.beans.MuhurtaProfile;
import app.astrosoft.beans.Place;
import app.astrosoft.beans.TaraBalamResult;
import app.astrosoft.consts.AstrosoftTableColumn;
import app.astrosoft.consts.Nakshathra;
import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Rasi;
import app.astrosoft.core.MuhurtaWindowsCalculator.Window;
import app.astrosoft.ui.table.DefaultColumnMetaData;
import app.astrosoft.ui.table.MapTableRow;
import app.astrosoft.ui.table.MapTableRowHelper;
import app.astrosoft.ui.table.TableData;
import app.astrosoft.ui.table.TableDataFactory;
import app.astrosoft.util.SwissHelper;
import swisseph.SweDate;

public class BalamCalendarModel {

    private final TimeZone timeZone;
    private final MuhurtaProfile primaryProfile;
    private final Place place;

    public BalamCalendarModel(TimeZone timeZone, MuhurtaProfile primaryProfile) {
        this(timeZone, primaryProfile, app.astrosoft.ui.AstroSoft.getPreferences().getPlace());
    }

    public BalamCalendarModel(TimeZone timeZone, MuhurtaProfile primaryProfile, Place place) {
        this.timeZone = timeZone;
        this.primaryProfile = primaryProfile;
        this.place = BalamSliceEvaluator.compatiblePlace(timeZone, place);
    }

    public TableData<MapTableRow> buildTable(int year, int month, MuhurtaProfile partnerProfile) {
        return buildTable(year, month, partnerProfile, false);
    }

    public TableData<MapTableRow> buildTable(int year, int month, MuhurtaProfile partnerProfile, boolean filter) {
        return buildTable(year, month, partnerProfile, filter ? BalamFilterMode.PERSONAL_BALAM : BalamFilterMode.NONE, filter);
    }

    public TableData<MapTableRow> buildTable(int year, int month, MuhurtaProfile partnerProfile,
            BalamFilterMode mode, boolean hideZeroMatchRows) {
        BalamFilterMode effectiveMode = mode != null ? mode : BalamFilterMode.NONE;
        List<BalamRowBean> engineRows = BalamCalendarEngine.generateCalendar(year, month, timeZone);
        List<Boolean> suitabilityFlags = evaluateSuitabilityFlags(engineRows, partnerProfile, effectiveMode);

        List<MapTableRow> tableRows = new ArrayList<MapTableRow>();
        List<AstrosoftTableColumn> cols = new ArrayList<AstrosoftTableColumn>();
        cols.add(AstrosoftTableColumn.Date);
        cols.add(AstrosoftTableColumn.TaraBalam);
        cols.add(AstrosoftTableColumn.ChandraBalam);
        if (partnerProfile != null) {
            cols.add(AstrosoftTableColumn.SpouseTaraBalam);
            cols.add(AstrosoftTableColumn.SpouseChandraBalam);
        }
        cols.add(AstrosoftTableColumn.Match);

        DefaultColumnMetaData meta = new DefaultColumnMetaData(cols);
        MapTableRowHelper helper = new MapTableRowHelper(meta);

        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, hh:mm a");
        sdf.setTimeZone(timeZone);

        Nakshathra birthNak = primaryProfile != null ? primaryProfile.getNakshathra() : null;
        Rasi birthRasi = primaryProfile != null ? primaryProfile.getRasi() : null;
        Nakshathra partnerNak = partnerProfile != null ? partnerProfile.getNakshathra() : null;
        Rasi partnerRasi = partnerProfile != null ? partnerProfile.getRasi() : null;

        for (int i = 0; i < engineRows.size(); i++) {
            Boolean suitable = suitabilityFlags.get(i);
            if (hideZeroMatchRows && effectiveMode != BalamFilterMode.NONE && !Boolean.TRUE.equals(suitable)) {
                continue;
            }
            BalamRowBean row = engineRows.get(i);
            Object taraObj = "-";
            Object chandraObj = "-";
            Object pTaraObj = "-";
            Object pChandraObj = "-";

            if (birthNak != null && birthRasi != null) {
                taraObj = MyMuhurta.getTaraBalamResult(birthNak, row.getTransitNakshathra());
                chandraObj = MyMuhurta.getChandraBalamResult(birthRasi, row.getTransitRasi());
            }
            if (partnerNak != null && partnerRasi != null) {
                pTaraObj = MyMuhurta.getTaraBalamResult(partnerNak, row.getTransitNakshathra());
                pChandraObj = MyMuhurta.getChandraBalamResult(partnerRasi, row.getTransitRasi());
            }

            EnumSet<Nakshathra> matches = null;
            if (taraObj instanceof TaraBalamResult && chandraObj instanceof ChandraBalamResult) {
                matches = MyMuhurta.find_tara_chandra_match(birthNak, birthRasi,
                    ((TaraBalamResult) taraObj).getTara().getNumber(),
                    ((ChandraBalamResult) chandraObj).getHouse().getHouseNumber()).getMatches();
            }
            if (pTaraObj instanceof TaraBalamResult && pChandraObj instanceof ChandraBalamResult) {
                EnumSet<Nakshathra> partnerMatches = MyMuhurta.find_tara_chandra_match(
                    partnerNak, partnerRasi, ((TaraBalamResult) pTaraObj).getTara().getNumber(),
                    ((ChandraBalamResult) pChandraObj).getHouse().getHouseNumber()).getMatches();
                if (matches == null) matches = partnerMatches;
                else matches.retainAll(partnerMatches);
            }
            Object matchCell = matches == null ? "-" : new BalamMatchCell(matches);

            BalamDateCell dateCell = new BalamDateCell(row, sdf, suitable);
            MapTableRow tRow = partnerProfile == null
                ? helper.createRow(dateCell, taraObj, chandraObj, matchCell)
                : helper.createRow(dateCell, taraObj, chandraObj, pTaraObj, pChandraObj, matchCell);
            tableRows.add(tRow);
        }

        return TableDataFactory.getTableData(tableRows);
    }

    private List<Boolean> evaluateSuitabilityFlags(List<BalamRowBean> rows, MuhurtaProfile partnerProfile, BalamFilterMode mode) {
        List<Boolean> flags = new ArrayList<>(rows.size());
        if (mode == BalamFilterMode.NONE) {
            for (int i = 0; i < rows.size(); i++) flags.add(null);
            return flags;
        }
        if (mode == BalamFilterMode.PERSONAL_BALAM) {
            for (BalamRowBean row : rows) {
                flags.add(BalamSliceEvaluator.isRowBalamAndStarSuitable(row, primaryProfile, partnerProfile, mode));
            }
            return flags;
        }

        // Event categories: share a single Sun/Moon SwissHelper, SunriseVara, and per-day window caches
        final SwissHelper swiss = new SwissHelper();
        final EnumSet<Planet> sunMoon = EnumSet.of(Planet.Sun, Planet.Moon);
        final PanchangaWindowEngine.LongitudeSource source = t -> {
            swiss.setSweDate(new SweDate(t / 86400000.0 + 2440587.5));
            EnumMap<Planet, Double> p = swiss.getPlanetaryPosition(sunMoon);
            return new double[]{p.get(Planet.Sun), p.get(Planet.Moon)};
        };
        final SunriseVara sunriseVara = SunriseVara.forPlace(timeZone, place);
        final Map<Long, List<Window>> dayWindowCache = new HashMap<>();
        final Map<Long, List<Window>> dayRahuYamaCache = new HashMap<>();

        for (BalamRowBean row : rows) {
            if (!BalamSliceEvaluator.isRowBalamAndStarSuitable(row, primaryProfile, partnerProfile, mode)) {
                flags.add(Boolean.FALSE);
                continue;
            }
            long rowStart = row.getStartTime().getTime();
            long rowEnd = row.getEndTime().getTime();
            List<Window> subhaHoras = collectCachedWindows(rowStart, rowEnd, dayWindowCache, true);
            if (subhaHoras.isEmpty()) {
                flags.add(Boolean.FALSE);
                continue;
            }
            List<Window> rahuYama = collectCachedWindows(rowStart, rowEnd, dayRahuYamaCache, false);
            boolean anySuitable = false;
            for (Window hora : subhaHoras) {
                if (!"Subha Hora".equals(hora.kind)) continue;
                List<PanchangaWindowEngine.Segment> segs = PanchangaWindowEngine.generate(
                    new Date(hora.start), new Date(hora.end), timeZone, source, sunriseVara);
                List<SubhaHoraSlice> slices = BalamSliceEvaluator.evaluateSlices(
                    Collections.singletonList(hora), rahuYama, segs, row, timeZone, sunriseVara,
                    primaryProfile, partnerProfile, mode);
                for (SubhaHoraSlice slice : slices) {
                    if (slice.isSuitable()) {
                        anySuitable = true;
                        break;
                    }
                }
                if (anySuitable) break;
            }
            flags.add(anySuitable);
        }
        return flags;
    }

    private List<Window> collectCachedWindows(long start, long end, Map<Long, List<Window>> cache, boolean subhaHora) {
        if (end <= start) return Collections.emptyList();
        Calendar day = Calendar.getInstance(timeZone);
        day.setTimeInMillis(start);
        day.set(Calendar.HOUR_OF_DAY, 0); day.set(Calendar.MINUTE, 0); day.set(Calendar.SECOND, 0); day.set(Calendar.MILLISECOND, 0);
        day.add(Calendar.DATE, -1);

        Calendar last = Calendar.getInstance(timeZone);
        last.setTimeInMillis(end - 1);
        last.set(Calendar.HOUR_OF_DAY, 0); last.set(Calendar.MINUTE, 0); last.set(Calendar.SECOND, 0); last.set(Calendar.MILLISECOND, 0);
        last.add(Calendar.DATE, 1);

        List<Window> out = new ArrayList<>();
        for (; !day.after(last); day.add(Calendar.DATE, 1)) {
            long key = day.getTimeInMillis();
            List<Window> dayList = cache.get(key);
            if (dayList == null) {
                dayList = subhaHora
                    ? MuhurtaWindowsCalculator.forDay((Calendar) day.clone(), place)
                    : MuhurtaWindowsCalculator.rahuYamaForDay((Calendar) day.clone(), place);
                cache.put(key, dayList);
            }
            for (Window w : dayList) {
                if (subhaHora && !"Subha Hora".equals(w.kind)) continue;
                Window overlap = w.clip(start, end);
                if (overlap != null) out.add(overlap);
            }
        }
        out.sort(Comparator.comparingLong(w -> w.start));
        return out;
    }

    public BalamDetails buildDetails(TableData<MapTableRow> data, int rowIndex, boolean hasPartner) {
        MapTableRow row = data.getRow(rowIndex);
        BalamDateCell dateCell = (BalamDateCell) row.getColumnData(AstrosoftTableColumn.Date);
        TaraBalamResult selfTara = asTara(row.getColumnData(AstrosoftTableColumn.TaraBalam));
        ChandraBalamResult selfChandra = asChandra(row.getColumnData(AstrosoftTableColumn.ChandraBalam));
        TaraBalamResult partnerTara = hasPartner ? asTara(row.getColumnData(AstrosoftTableColumn.SpouseTaraBalam)) : null;
        ChandraBalamResult partnerChandra = hasPartner ? asChandra(row.getColumnData(AstrosoftTableColumn.SpouseChandraBalam)) : null;
        return new BalamDetails(dateCell, selfTara, selfChandra, partnerTara, partnerChandra);
    }

    private TaraBalamResult asTara(Object value) {
        return value instanceof TaraBalamResult ? (TaraBalamResult) value : null;
    }

    private ChandraBalamResult asChandra(Object value) {
        return value instanceof ChandraBalamResult ? (ChandraBalamResult) value : null;
    }

    public static class BalamDetails {
        private final BalamDateCell dateCell;
        private final TaraBalamResult selfTara;
        private final ChandraBalamResult selfChandra;
        private final TaraBalamResult partnerTara;
        private final ChandraBalamResult partnerChandra;

        public BalamDetails(BalamDateCell dateCell,
                            TaraBalamResult selfTara,
                            ChandraBalamResult selfChandra,
                            TaraBalamResult partnerTara,
                            ChandraBalamResult partnerChandra) {
            this.dateCell = dateCell;
            this.selfTara = selfTara;
            this.selfChandra = selfChandra;
            this.partnerTara = partnerTara;
            this.partnerChandra = partnerChandra;
        }

        public BalamDateCell getDateCell() { return dateCell; }
        public TaraBalamResult getSelfTara() { return selfTara; }
        public ChandraBalamResult getSelfChandra() { return selfChandra; }
        public TaraBalamResult getPartnerTara() { return partnerTara; }
        public ChandraBalamResult getPartnerChandra() { return partnerChandra; }
    }

    public List<BalamRowBean> filterAndTrimRows(List<BalamRowBean> rawRows, MuhurtaProfile partnerProfile) {
        return filterAndTrimRows(rawRows, partnerProfile, BalamFilterMode.PERSONAL_BALAM);
    }

    public List<BalamRowBean> filterAndTrimRows(List<BalamRowBean> rawRows, MuhurtaProfile partnerProfile, BalamFilterMode mode) {
        if (rawRows == null || rawRows.isEmpty()) {
            return new ArrayList<BalamRowBean>();
        }
        BalamFilterMode effectiveMode = mode != null ? mode : BalamFilterMode.NONE;
        if (effectiveMode == BalamFilterMode.NONE) {
            return new ArrayList<>(rawRows);
        }
        List<Boolean> flags = evaluateSuitabilityFlags(rawRows, partnerProfile, effectiveMode);
        List<BalamRowBean> filtered = new ArrayList<BalamRowBean>();
        for (int i = 0; i < rawRows.size(); i++) {
            if (Boolean.TRUE.equals(flags.get(i))) {
                filtered.add(rawRows.get(i));
            }
        }
        return filtered;
    }
}
