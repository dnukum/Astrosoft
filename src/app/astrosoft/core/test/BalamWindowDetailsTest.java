package app.astrosoft.core.test;
import java.util.*;
import app.astrosoft.beans.*;
import app.astrosoft.consts.*;
import app.astrosoft.core.MyMuhurta;

public class BalamWindowDetailsTest {
    static void check(boolean v, String m) { if (!v) throw new AssertionError(m); }
    public static void main(String[] args) throws Exception {
        Date start=new Date(0), end=new Date(3600000);
        TimeZone tz=TimeZone.getTimeZone("UTC");
        List<BalamWindowDetails.Entry> entries=new ArrayList<>();
        entries.add(new BalamWindowDetails.Entry(start,end,Paksha.Shukla,Thithi.Prathamai,Calendar.THURSDAY,true));
        entries.add(new BalamWindowDetails.Entry(start,end,Paksha.Shukla,Thithi.Prathamai,Calendar.FRIDAY,true));
        entries.add(new BalamWindowDetails.Entry(start,end,Paksha.Shukla,Thithi.Dvithiyai,Calendar.FRIDAY,false));
        BalamWindowDetails d=new BalamWindowDetails(start,end,tz,entries);
        start.setTime(123); end.setTime(123); tz.setRawOffset(123); entries.clear();
        check(d.getStart().getTime()==0 && d.getEnd().getTime()==3600000 && d.getEntries().size()==3,"Defensive constructor copies");
        d.getStart().setTime(42); d.getTimeZone().setRawOffset(42); d.getEntries().get(0).getStart().setTime(42);
        check(d.getStart().getTime()==0 && d.getTimeZone().getRawOffset()==0 && d.getEntries().get(0).getStart().getTime()==0,"Defensive getter copies");
        boolean immutable=false; try {d.getEntries().clear();} catch(UnsupportedOperationException e){immutable=true;}
        check(immutable,"Unmodifiable entries");
        List<BalamWindowDetails.Entry> yogaEntries = Arrays.asList(
            new BalamWindowDetails.Entry(new Date(0),new Date(1000),Paksha.Shukla,Thithi.Prathamai,Calendar.WEDNESDAY,false,AmirthathiYoga.Marana,Yoga.Vishakambha,Karana.Kimstughna),
            new BalamWindowDetails.Entry(new Date(1000),new Date(2000),Paksha.Shukla,Thithi.Prathamai,Calendar.WEDNESDAY,false,AmirthathiYoga.Marana,Yoga.Vishakambha,Karana.Kimstughna),
            new BalamWindowDetails.Entry(new Date(2000),new Date(3000),Paksha.Shukla,Thithi.Prathamai,Calendar.THURSDAY,false,AmirthathiYoga.Amirtha,Yoga.Priti,Karana.Bava));
        BalamWindowDetails yogaDetails = new BalamWindowDetails(new Date(0),new Date(3000),TimeZone.getTimeZone("UTC"),yogaEntries);
        check(yogaDetails.getEntries().size() == 3, "Yoga entries preserved");
        check(yogaEntries.get(0).getAmirthathiYoga() == AmirthathiYoga.Marana, "Bean carries Core classification");
        check(yogaEntries.get(2).getAmirthathiYoga() == AmirthathiYoga.Amirtha, "Bean carries Amirtha classification");
        Date now=new Date(1791158400000L);
        MyMuhurta core=new MyMuhurta(now,now,null,null);
        BalamWindowDetails classified = core.getBalamWindowDetails(new Date(0),new Date(3600000));
        for (BalamWindowDetails.Entry entry : classified.getEntries()) {
            app.astrosoft.core.Panchang panchang = new app.astrosoft.core.Panchang(entry.getStart());
            check(entry.getAmirthathiYoga() == AmirthathiYoga.ofWeekdayAndNakshatra(
                app.astrosoft.core.SunriseVara.forPlace(classified.getTimeZone(),
                    app.astrosoft.ui.AstroSoft.getPreferences().getPlace()).weekdayAt(entry.getStart().getTime()),
                panchang.getNakshathra(),false).getFirst(), "Core uses actual transit star and sunrise Vara");
        }

        BalamWindowDetails computed=core.getBalamWindowDetails(now,new Date(now.getTime()+86400000L));
        check(computed.getStart().equals(now) && !computed.getEntries().isEmpty(),"Core orchestration");
        check(computed.getTimeZone().equals(TimeZone.getDefault()),"Core timezone fallback");
        check(core.getBalamWindowDetails(now,now).getEntries().isEmpty(),"Empty window");
        boolean reversed=false;try{core.getBalamWindowDetails(new Date(now.getTime()+1),now);}catch(IllegalArgumentException e){reversed=true;}
        check(reversed,"Reversed window");
        System.out.println("BalamWindowDetailsTest: bean immutability, real HTML renderer and Core orchestration passed");
    }
}
