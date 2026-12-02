package kr.ac.unilife.calendar;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import java.util.regex.*;
import kr.ac.unilife.domain.University;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.util.HtmlUtils;

/** Parsers for the two independently verified public university calendar formats. */
public final class OfficialCalendarProvider implements UniversityCalendarProvider {
    private static final Pattern DL = Pattern.compile("<dl\\b[^>]*>(.*?)</dl>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern DATE_PAIR = Pattern.compile("jf_chk_cal_class\\('([0-9]{4}\\.[0-9]{2}\\.[0-9]{2})','([0-9]{4}\\.[0-9]{2}\\.[0-9]{2})'\\)");
    private final SourceMetadata metadata;
    private final OfficialSourceClient client;
    private final boolean dongyang;

    OfficialCalendarProvider(OfficialSourceClient client, boolean dongyang) {
        this.client = client; this.dongyang = dongyang;
        String host = dongyang ? "https://www.dongyang.ac.kr" : "https://www.yonsei.ac.kr";
        metadata = new SourceMetadata(dongyang ? "dongyang-html" : "yonsei-html",
            dongyang ? "dongyang-mirae-main" : "yonsei-sinchon", "OFFICIAL_HTML",
            URI.create(host + (dongyang ? "/dongyang/71/subview.do" : "/sc/272/subview.do")),
            URI.create(host + (dongyang ? "/haksaSchdule/dongyang/yearSchdul.do" : "/schdulMng/sc/28/yearSchdul.do")),
            URI.create(host + "/robots.txt"), Instant.parse("2026-11-09T00:00:00Z"),
            "공개 HTML·robots 확인; 일정은 변경될 수 있습니다. " + (dongyang ? "3월~다음 해 2월 학년도 기준." : "연간 공개 목록 기준, 중복 항목 통합."));
    }
    @Override public boolean supports(University university) {
        return university != null && metadata.universityKey().equals(university.getCatalogKey());
    }
    @Override public SourceMetadata getSourceMetadata() { return metadata; }
    @Override public boolean validateSource() throws Exception {
        return client.validatePolicy(metadata);
    }
    @Override public List<Event> fetchEvents(University university, Period period) throws Exception {
        if (!supports(university)) throw new IllegalArgumentException("University/provider mismatch");
        int first = period.from().getYear() - (dongyang && period.from().getMonthValue() < 3 ? 1 : 0);
        int last = period.to().getYear() - (dongyang && period.to().getMonthValue() < 3 ? 1 : 0);
        if (last - first > 1) throw new IllegalArgumentException("Sync at most two source years per run");
        Map<String, Event> events = new LinkedHashMap<>();
        for (int year = first; year <= last; year++) {
            for (Event event : parseHtml(client.fetchYear(metadata, year), year)) {
                // Cache complete source-year cohorts, including the following January/February.
                events.putIfAbsent(event.externalKey(), event);
            }
        }
        return List.copyOf(events.values());
    }

    List<Event> parseHtml(String html, int year) {
        if (html == null || html.length() > 2_000_000
            || !Pattern.compile("id=[\"']year[\"'][^>]*value=[\"']" + year + "[\"']").matcher(html).find())
            throw new IllegalStateException("Official calendar year/structure mismatch");
        List<String[]> rows = new ArrayList<>();
        // shortcut: fixed verified dl/dt/dd fragments; reject changed structure rather than silently erase data.
        Matcher blocks = dongyang
            ? Pattern.compile("<div class=\"scheList\">(.*?)</ul>", Pattern.DOTALL).matcher(html)
            : Pattern.compile("id=\"timeTableList\"[^>]*>(.*)", Pattern.DOTALL).matcher(html);
        while (blocks.find()) {
            Matcher dl = DL.matcher(blocks.group(1));
            while (dl.find()) {
                String date = element(dl.group(1), "dt"), title = element(dl.group(1), "dd");
                if (date.isBlank() || title.isBlank()) throw new IllegalStateException("Incomplete official event");
                rows.add(new String[]{date, title});
            }
        }
        if (rows.isEmpty()) throw new IllegalStateException("Official calendar returned no events");
        List<LocalDate[]> pairs = new ArrayList<>();
        if (dongyang) {
            Matcher dates = DATE_PAIR.matcher(html);
            while (dates.find()) pairs.add(new LocalDate[]{LocalDate.parse(dates.group(1).replace('.', '-')), LocalDate.parse(dates.group(2).replace('.', '-'))});
            if (pairs.size() != rows.size()) throw new IllegalStateException("Official date/title count mismatch");
        }
        Map<String, Event> unique = new LinkedHashMap<>();
        Map<String, Integer> occurrences = new HashMap<>();
        for (int i = 0; i < rows.size(); i++) {
            String date = rows.get(i)[0], title = rows.get(i)[1];
            LocalDate start, end;
            if (dongyang) {
                start = pairs.get(i)[0]; end = pairs.get(i)[1];
                Matcher md = Pattern.compile("([0-9]{2})\\.([0-9]{2})").matcher(date);
                List<String> visible = new ArrayList<>(); while (md.find()) visible.add(md.group());
                String startText = String.format("%02d.%02d", start.getMonthValue(), start.getDayOfMonth());
                String endText = String.format("%02d.%02d", end.getMonthValue(), end.getDayOfMonth());
                if (visible.isEmpty() || !visible.getFirst().equals(startText) || visible.size() > 2
                    || (visible.size() == 2 && !visible.get(1).equals(endText))
                    || (visible.size() == 1 && !start.equals(end))
                    || start.isBefore(LocalDate.of(year, 3, 1)) || start.isAfter(YearMonth.of(year + 1, 2).atEndOfMonth()))
                    throw new IllegalStateException("Official visible/script dates mismatch");
            } else {
                Matcher md = Pattern.compile("^([0-9]{2})-([0-9]{2})\\s*\\([^)]*\\)(?:\\s*~\\s*([0-9]{1,2})\\s*\\([^)]*\\))?$").matcher(date);
                if (!md.matches()) throw new IllegalStateException("Unknown official date format: " + date);
                start = LocalDate.of(year, Integer.parseInt(md.group(1)), Integer.parseInt(md.group(2)));
                end = start;
                if (md.group(3) != null) {
                    int day = Integer.parseInt(md.group(3));
                    YearMonth month = YearMonth.from(start);
                    if (day < start.getDayOfMonth()) month = month.plusMonths(1);
                    end = month.atDay(day);
                }
            }
            String duplicate = title + "|" + start + "|" + end;
            if (unique.containsKey(duplicate)) continue;
            int ordinal = occurrences.merge(title, 1, Integer::sum);
            String key = year + ":" + hash(metadata.providerId() + "|" + year + "|" + title + "|" + ordinal);
            unique.put(duplicate, new Event(key, title, "공식 학사일정", start, end, null, null, true, "ACADEMIC", metadata.sourceUrl().toString()));
        }
        return List.copyOf(unique.values());
    }
    private static String element(String html, String tag) {
        Matcher m = Pattern.compile("<" + tag + "\\b[^>]*>(.*?)</" + tag + ">", Pattern.DOTALL | Pattern.CASE_INSENSITIVE).matcher(html);
        if (!m.find()) return "";
        return HtmlUtils.htmlUnescape(m.group(1).replaceAll("(?s)<!--.*?-->", "").replaceAll("<[^>]*>", " ")).replaceAll("\\s+", " ").trim();
    }
    private static String hash(String text) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    @Configuration
    static class Registration {
        @Bean UniversityCalendarProvider dongyangCalendarProvider(OfficialSourceClient client) { return new OfficialCalendarProvider(client, true); }
        @Bean UniversityCalendarProvider yonseiCalendarProvider(OfficialSourceClient client) { return new OfficialCalendarProvider(client, false); }
    }
}
