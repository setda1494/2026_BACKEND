package kr.ac.unilife.calendar;

import java.net.URI;
import java.time.*;
import java.util.*;
import java.util.regex.*;
import kr.ac.unilife.domain.University;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/** Official university-wide academic calendar, not a department-specific mirror. */
@Component
public class SnuCalendarProvider implements UniversityCalendarProvider {
    private static final URI PAGE=URI.create("https://www.snu.ac.kr/academics/resources/calendar");
    private static final SourceMetadata METADATA=new SourceMetadata("snu-official-html","seoul-national-main","OFFICIAL_HTML",PAGE,PAGE,
        URI.create("https://www.snu.ac.kr/robots.txt"),Instant.parse("2026-11-09T22:05:53Z"),
        "서울대학교 대표홈 공식 학사일정, 3월~다음 해 2월. 일정은 변경될 수 있습니다.");
    private static final Pattern MONTH=Pattern.compile("<span\\b[^>]*class=[\"']month-text[\"'][^>]*>(.*?)</span>",Pattern.DOTALL);
    private static final Pattern ROW=Pattern.compile("<div\\b[^>]*class=[\"']work[\"'][^>]*>\\s*<p\\b[^>]*class=[\"']day[\"'][^>]*>(.*?)</p>\\s*<p\\b[^>]*class=[\"']desc[\"'][^>]*>(.*?)</p>\\s*</div>",Pattern.DOTALL);
    private final OfficialSourceClient client;
    public SnuCalendarProvider(OfficialSourceClient client){this.client=client;}
    public boolean supports(University university){return university!=null&&METADATA.universityKey().equals(university.getCatalogKey());}
    public SourceMetadata getSourceMetadata(){return METADATA;}
    public boolean validateSource()throws Exception{return client.validatePolicy(METADATA);}
    public List<Event> fetchEvents(University university,Period period)throws Exception{
        if(!supports(university))throw new IllegalArgumentException("University/provider mismatch");
        int first=period.from().getYear()-(period.from().getMonthValue()<3?1:0),last=period.to().getYear()-(period.to().getMonthValue()<3?1:0);
        if(last-first>1)throw new IllegalArgumentException("Sync at most two source years per run");
        List<Event> result=new ArrayList<>();
        for(int year=first;year<=last;year++)result.addAll(parseHtml(client.fetchPage(METADATA,URI.create(PAGE+"?year="+year)),year));
        return List.copyOf(result);
    }
    List<Event> parseHtml(String html,int year){
        if(html==null||html.length()>2_000_000)throw new IllegalStateException("Invalid official calendar document");
        Matcher scope=Pattern.compile("<section\\b[^>]*class=[\"'][^\"']*\\bcalendar\\b[^\"']*[\"'][^>]*>(.*?)</section>",Pattern.DOTALL).matcher(html);
        if(!scope.find())throw new IllegalStateException("Official calendar section missing");
        String content=scope.group(1);
        if(!Pattern.compile("<h3\\b[^>]*>\\s*"+year+"학년도\\s*</h3>").matcher(content).find())throw new IllegalStateException("Official academic year mismatch");
        List<String> labels=new ArrayList<>();List<Integer> starts=new ArrayList<>(),ends=new ArrayList<>();Matcher months=MONTH.matcher(content);
        while(months.find()){labels.add(plain(months.group(1)));starts.add(months.start());ends.add(months.end());}
        if(labels.size()!=12)throw new IllegalStateException("Incomplete official academic calendar months");
        Map<String,Event> unique=new LinkedHashMap<>();Map<String,Integer> occurrences=new HashMap<>();
        for(int i=0;i<12;i++){
            int expectedMonth=(i+2)%12+1,actualYear=year+(expectedMonth<3?1:0);
            Matcher label=Pattern.compile("^(?:([0-9]{4})년\\s*)?([0-9]{1,2})월$").matcher(labels.get(i));
            if(!label.matches()||Integer.parseInt(label.group(2))!=expectedMonth||label.group(1)!=null&&Integer.parseInt(label.group(1))!=actualYear)throw new IllegalStateException("Official month order/year mismatch");
            String block=content.substring(ends.get(i),i==11?content.length():starts.get(i+1));
            long count=Pattern.compile("<div\\b[^>]*class=[\"']work[\"'][^>]*>").matcher(block).results().count();int parsed=0;
            Matcher rows=ROW.matcher(block);
            while(rows.find()){
                parsed++;String date=plain(rows.group(1)),title=plain(rows.group(2));String[] range=date.split("\\s*~\\s*",-1);
                if(title.isBlank()||range.length>2||range.length==0)throw new IllegalStateException("Malformed official event");
                LocalDate start=date(range[0],actualYear,expectedMonth,null),end=range.length==1?start:date(range[1],actualYear,expectedMonth,start);
                if(start.getYear()!=actualYear||start.getMonthValue()!=expectedMonth)throw new IllegalStateException("Official event does not match month heading");
                String dedup=title+"|"+start+"|"+end;if(unique.containsKey(dedup))continue;
                int ordinal=occurrences.merge(title,1,Integer::sum);String key=year+":"+CalendarSyncService.hash(METADATA.providerId()+"|"+year+"|"+title+"|"+ordinal);
                unique.put(dedup,new Event(key,title,"서울대학교 공식 학사일정",start,end,null,null,true,"ACADEMIC",PAGE.toString()));
            }
            if(count==0||parsed!=count)throw new IllegalStateException("Empty or changed official month; previous data retained");
        }
        if(unique.isEmpty())throw new IllegalStateException("Official academic calendar returned no events");
        return List.copyOf(unique.values());
    }
    private LocalDate date(String value,int year,int month,LocalDate start){
        String text=value.replaceAll("\\([월화수목금토일]\\)","").replaceAll("\\s+","");
        if(text.matches("[0-9]{1,2}"))return LocalDate.of(year,month,Integer.parseInt(text));
        Matcher parts=Pattern.compile("^(?:([0-9]{4})\\.)?([0-9]{1,2})\\.([0-9]{1,2})\\.?$").matcher(text);
        if(!parts.matches())throw new IllegalStateException("Unknown official calendar date format");
        int parsedMonth=Integer.parseInt(parts.group(2)),parsedYear=parts.group(1)==null?year:Integer.parseInt(parts.group(1));
        if(parts.group(1)==null&&start!=null&&parsedMonth<start.getMonthValue())parsedYear++;
        return LocalDate.of(parsedYear,parsedMonth,Integer.parseInt(parts.group(3)));
    }
    private static String plain(String value){return HtmlUtils.htmlUnescape(value.replaceAll("(?s)<!--.*?-->","").replaceAll("<[^>]*>"," ")).replace('\u00a0',' ').replaceAll("\\s+"," ").trim();}
}
