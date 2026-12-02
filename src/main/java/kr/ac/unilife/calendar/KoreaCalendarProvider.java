package kr.ac.unilife.calendar;

import java.net.URI;
import java.time.*;
import java.util.*;
import java.util.regex.*;
import kr.ac.unilife.domain.University;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/** Official academic affairs semester tables contain the full ranges absent from the homepage. */
@Component
public class KoreaCalendarProvider implements UniversityCalendarProvider {
    private static final URI PAGE=URI.create("https://registrar.korea.ac.kr/eduinfo/affairs/schedule.do");
    private static final SourceMetadata METADATA=new SourceMetadata("korea-registrar-html","korea-seoul","OFFICIAL_HTML",PAGE,PAGE,
        URI.create("https://registrar.korea.ac.kr/robots.txt"),Instant.parse("2026-11-09T00:00:00Z"),
        "고려대학교 학사팀 공개 학기별 표; 3월~다음 해 2월 학년도 기준, 중복 제거. 일정 변경 가능.");
    private final OfficialSourceClient client;
    public KoreaCalendarProvider(OfficialSourceClient client){this.client=client;}
    @Override public boolean supports(University university){return university!=null&&METADATA.universityKey().equals(university.getCatalogKey());}
    @Override public SourceMetadata getSourceMetadata(){return METADATA;}
    @Override public boolean validateSource()throws Exception{return client.validatePolicy(METADATA);}
    @Override public List<Event> fetchEvents(University university,Period period)throws Exception {
        if(!supports(university))throw new IllegalArgumentException("University/provider mismatch");
        int first=period.from().getYear()-(period.from().getMonthValue()<3?1:0);
        int last=period.to().getYear()-(period.to().getMonthValue()<3?1:0);
        if(last-first>1)throw new IllegalArgumentException("Sync at most two source years per run");
        String index=client.fetchPage(METADATA,PAGE);
        List<Event> result=new ArrayList<>();
        for(int year=first;year<=last;year++) {
            String firstCategory=categoryFor(index,year,1),secondCategory=categoryFor(index,year,2);
            String one=client.fetchPage(METADATA,semesterPage(year,1,firstCategory));
            String two=client.fetchPage(METADATA,semesterPage(year,2,secondCategory));
            result.addAll(parseYear(one,two,year));
        }
        return List.copyOf(result);
    }
    private static URI semesterPage(int year,int semester,String category){
        return URI.create(PAGE+"?cYear="+year+"&hakGi="+semester+"&srCategoryId1="+category);
    }
    static String categoryFor(String html,int year,int semester){
        List<Map<String,String>> options=options(html);
        return options.stream().filter(a->Integer.toString(year).equals(a.get("data-year"))&&Integer.toString(semester).equals(a.get("data-term")))
            .map(a->a.get("value")).filter(Objects::nonNull).findFirst().orElseThrow(()->new IllegalStateException("Official academic year not published"));
    }
    List<Event> parseYear(String first,String second,int year){
        Map<String,RawEvent> unique=new LinkedHashMap<>();
        for(int term=1;term<=2;term++)for(RawEvent value:parseSemester(term==1?first:second,year,term)){
            // Semester 1 repeats the previous academic year's February; its authoritative cohort is semester 2.
            if(value.start().isBefore(LocalDate.of(year,3,1)))continue;
            unique.putIfAbsent(value.title()+"|"+value.start()+"|"+value.end(),value);
        }
        if(unique.isEmpty())throw new IllegalStateException("Official calendar contains no academic-year events");
        List<Event> result=new ArrayList<>();Map<String,Integer> occurrences=new HashMap<>();
        for(RawEvent value:unique.values()){
            int ordinal=occurrences.merge(value.title(),1,Integer::sum);
            String key=year+":"+CalendarSyncService.hash(METADATA.providerId()+"|"+year+"|"+value.title()+"|"+ordinal);
            result.add(new Event(key,value.title(),"고려대학교 학사팀 공식 학사일정",value.start(),value.end(),null,null,true,"ACADEMIC",PAGE.toString()));
        }
        return List.copyOf(result);
    }
    private record RawEvent(String title,LocalDate start,LocalDate end){}
    private List<RawEvent> parseSemester(String html,int year,int semester){
        if(html==null||html.length()>2_000_000)throw new IllegalStateException("Invalid official semester document");
        String expectedCategory=categoryFor(html,year,semester);
        long selected=options(html).stream().filter(a->"true".equals(a.get("selected"))&&Integer.toString(year).equals(a.get("data-year"))
            &&Integer.toString(semester).equals(a.get("data-term"))&&expectedCategory.equals(a.get("value"))).count();
        if(selected!=1)throw new IllegalStateException("Official semester selection mismatch");
        Matcher container=Pattern.compile("<div\\b[^>]*class=\"college_schedule\"[^>]*>(.*)",Pattern.DOTALL).matcher(html);
        if(!container.find())throw new IllegalStateException("Official calendar container missing");
        Matcher table=Pattern.compile("<table\\b[^>]*>(.*?)</table>",Pattern.DOTALL).matcher(container.group(1));
        if(!table.find()||!text(table.group(1)).contains(semester+"학기 행사일정표"))throw new IllegalStateException("Official semester table missing");
        List<RawEvent> result=new ArrayList<>();int month=0,remaining=0;
        Matcher rows=Pattern.compile("<tr\\b[^>]*>(.*?)</tr>",Pattern.DOTALL).matcher(table.group(1));
        while(rows.find()){
            String row=rows.group(1);
            Matcher header=Pattern.compile("<th\\b([^>]*)>(.*?)</th>",Pattern.DOTALL).matcher(row);
            if(header.find()){
                if(remaining!=0)throw new IllegalStateException("Official calendar month rowspan changed");
                Matcher number=Pattern.compile("class=\"month([0-9]{1,2})\"").matcher(header.group(2));
                if(!number.find())throw new IllegalStateException("Official calendar month missing");
                month=Integer.parseInt(number.group(1));
                if(!text(header.group(2)).equals(month+"월")||month<1||month>12||(semester==1&&(month<2||month>8))||(semester==2&&month>2&&month<8))
                    throw new IllegalStateException("Official calendar month mismatch");
                String span=attributes(header.group(1)).get("rowspan");
                if(span==null||!span.matches("[1-9][0-9]{0,2}"))throw new IllegalStateException("Official calendar rowspan missing");
                remaining=Integer.parseInt(span);
            }
            if(month==0||remaining<=0)throw new IllegalStateException("Official calendar month carry missing");
            Matcher cells=Pattern.compile("<td\\b([^>]*)>(.*?)</td>",Pattern.DOTALL).matcher(row);
            if(!cells.find()||!Arrays.asList(attributes(cells.group(1)).getOrDefault("class","").split(" ")).contains("dateInfo"))
                throw new IllegalStateException("Official calendar date column missing");
            String date=text(cells.group(2)).replaceAll("\\s+","");
            Matcher dates=Pattern.compile("^([0-9]{1,2})\\([월화수목금토일]\\)(?:~([0-9]{1,2})\\([월화수목금토일]\\))?$").matcher(date);
            if(!dates.matches())throw new IllegalStateException("Unknown official semester date format");
            if(!cells.find())throw new IllegalStateException("Official calendar title column missing");
            String title=text(cells.group(2));
            if(title.isBlank()||cells.find())throw new IllegalStateException("Official calendar columns changed");
            int actualYear=year+(semester==2&&month<3?1:0);
            LocalDate start=LocalDate.of(actualYear,month,Integer.parseInt(dates.group(1)));
            LocalDate end=dates.group(2)==null?start:LocalDate.of(actualYear,month,Integer.parseInt(dates.group(2)));
            if(end.isBefore(start))throw new IllegalStateException("Ambiguous official semester range");
            result.add(new RawEvent(title,start,end));remaining--;
        }
        if(result.isEmpty()||remaining!=0)throw new IllegalStateException("Empty or incomplete official semester table");
        return result;
    }
    private static List<Map<String,String>> options(String html){
        if(html==null)throw new IllegalStateException("Official year selector missing");
        Matcher selector=Pattern.compile("<select\\b[^>]*id=\"sCateYear\"[^>]*>(.*?)</select>",Pattern.DOTALL).matcher(html);
        if(!selector.find())throw new IllegalStateException("Official year selector missing");
        List<Map<String,String>> result=new ArrayList<>();
        Matcher option=Pattern.compile("<option\\b([^>]*)>.*?</option>",Pattern.DOTALL).matcher(selector.group(1));
        while(option.find()){
            Map<String,String> a=attributes(option.group(1));
            if(a.getOrDefault("value","").matches("[0-9]{1,9}"))result.add(a);
        }
        return result;
    }
    private static Map<String,String> attributes(String value){
        Map<String,String> result=new HashMap<>();
        Matcher matcher=Pattern.compile("([a-zA-Z][a-zA-Z0-9_-]*)\\s*=\\s*([\"'])(.*?)\\2").matcher(value);
        while(matcher.find())result.put(matcher.group(1),matcher.group(3));
        if(Pattern.compile("\\bselected(?:\\s*=|\\s|$)").matcher(value).find())result.put("selected","true");
        return result;
    }
    private static String text(String value){return HtmlUtils.htmlUnescape(value.replaceAll("(?s)<!--.*?-->","").replaceAll("<[^>]*>"," ")).replace('\u00a0',' ').replaceAll("\\s+"," ").trim();}
}
