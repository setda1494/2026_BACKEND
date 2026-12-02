package kr.ac.unilife.web;

import java.security.Principal;
import java.time.*;
import kr.ac.unilife.service.IntegratedCalendarService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class CalendarController {
    private final IntegratedCalendarService calendar;
    private final Clock clock;
    public CalendarController(IntegratedCalendarService calendar,Clock clock) { this.calendar=calendar; this.clock=clock; }
    @GetMapping("/calendar") String calendar(Principal principal,@RequestParam(required=false) String month,@RequestParam(defaultValue="all") String filter,Model model) {
        YearMonth period;
        try {
            if(month!=null&&!month.matches("\\d{4}-\\d{2}")) throw new DateTimeException("month");
            period=month==null?YearMonth.now(clock):YearMonth.parse(month);
            if(period.getYear()<1900||period.getYear()>2100||!IntegratedCalendarService.validFilter(filter)) throw new DateTimeException("range");
        } catch(DateTimeException invalid) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"1900년부터 2100년까지의 월과 올바른 필터를 선택해 주세요."); }
        model.addAllAttributes(calendar.month(principal.getName(),period,filter));
        model.addAttribute("holidayStatus",calendar.holidayStatus());
        model.addAttribute("pageTitle","통합 캘린더"); return "calendar";
    }

    @GetMapping("/api/calendar/events") @ResponseBody
    org.springframework.http.ResponseEntity<java.util.List<java.util.Map<String,Object>>> events(Principal principal,@RequestParam String start,@RequestParam String end,@RequestParam(defaultValue="all") String filter) {
        try {
            LocalDate from=rangeDate(start),until=rangeDate(end);
            if(!until.isAfter(from)||until.isAfter(from.plusDays(93))||from.getYear()<1900||until.isAfter(LocalDate.of(2101,1,1))||!IntegratedCalendarService.validFilter(filter)) throw new IllegalArgumentException("range");
            return org.springframework.http.ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore()).body(calendar.feed(principal.getName(),from,until,filter));
        } catch(DateTimeException|IllegalArgumentException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"1900~2100년 범위에서 최대 93일과 올바른 종류를 선택해 주세요.");
        }
    }
    private static LocalDate rangeDate(String value) {
        return value.matches("\\d{4}-\\d{2}-\\d{2}")?LocalDate.parse(value):OffsetDateTime.parse(value).withOffsetSameInstant(ZoneOffset.ofHours(9)).toLocalDate();
    }
}
