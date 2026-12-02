package kr.ac.unilife;

import java.time.*;
import java.util.*;
import kr.ac.unilife.calendar.AcademicCalendarService;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class IntegratedCalendarTest {
    AccountService accounts=mock(AccountService.class);
    ItemRepository items=mock(ItemRepository.class);
    CourseRepository courses=mock(CourseRepository.class);
    MemberRepository members=mock(MemberRepository.class);
    TaskRepository tasks=mock(TaskRepository.class);
    AcademicCalendarService academic=mock(AcademicCalendarService.class);
    IntegratedCalendarService calendar;
    @BeforeEach void setup() {
        var user=mock(AppUser.class); when(user.getId()).thenReturn(7L); when(accounts.current("a@example.com")).thenReturn(user);
        when(items.findByOwnerIdOrderByDueAtAsc(7L)).thenReturn(List.of());
        when(courses.findByOwnerIdOrderByDayOfWeekAscStartsAtAsc(7L)).thenReturn(List.of());
        when(members.findByUserIdOrderByIdDesc(7L)).thenReturn(List.of());
        when(academic.schoolSummary(eq("a@example.com"),any(),any())).thenReturn(Views.map("selected",false,"supportStatus","MANUAL_ONLY","lastSuccessfulSyncAt","","events",List.of()));
        calendar=new IntegratedCalendarService(accounts,items,courses,members,tasks,academic,Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"),ZoneOffset.UTC),mock(kr.ac.unilife.holiday.HolidayService.class),mock(StudySessionRepository.class));
    }
    @SuppressWarnings("unchecked") List<Map<String,Object>> days(Map<String,Object> month) { return (List<Map<String,Object>>)month.get("days"); }
    @SuppressWarnings("unchecked") List<Map<String,Object>> events(Map<String,Object> day) { return (List<Map<String,Object>>)day.get("events"); }
    @Test void expandsWeeklyCoursesOnlyInsideMonthAndFiltersPersonalItems() {
        var c=new Course(); c.setTitle("자료구조"); c.setDayOfWeek(1); c.setStartsAt(LocalTime.of(9,0)); c.setEndsAt(LocalTime.of(10,0)); c.setLocation("201");
        when(courses.findByOwnerIdOrderByDayOfWeekAscStartsAtAsc(7L)).thenReturn(List.of(c));
        var own=new WorkItem(); own.setTitle("내 과제"); own.setKind(Kind.ASSIGNMENT); own.setDueAt(LocalDateTime.parse("2026-12-07T18:00")); own.setNotes("");
        var outside=new WorkItem(); outside.setTitle("다음 달"); outside.setKind(Kind.ASSIGNMENT); outside.setDueAt(LocalDateTime.parse("2027-01-01T00:00")); outside.setNotes("");
        when(items.findByOwnerIdOrderByDueAtAsc(7L)).thenReturn(List.of(own,outside));
        var month=calendar.month("a@example.com",YearMonth.of(2026,12),"all");
        assertThat(month.get("eventCount")).isEqualTo(5);
        assertThat(days(month).stream().flatMap(d->events(d).stream()).map(e->e.get("title"))).doesNotContain("다음 달");
        assertThat(calendar.month("a@example.com",YearMonth.of(2026,12),"assignment").get("eventCount")).isEqualTo(1);
        verify(items,times(2)).findByOwnerIdOrderByDueAtAsc(7L);
        verify(items,never()).findAll();
    }
    @Test void officialInclusiveDateRangeSpansYearBoundaryAndRetainsSource() {
        when(academic.schoolSummary(eq("a@example.com"),any(),any())).thenReturn(Views.map("selected",true,"supportStatus","DEGRADED","lastSuccessfulSyncAt","2026-12-01T04:00","events",List.of(Views.map("title","겨울 방학","startDate","2026-12-30","endDate","2027-01-02","sourceUrl","https://university.example/calendar","description","공식 안내","allDay",true))));
        var month=calendar.month("a@example.com",YearMonth.of(2027,1),"school");
        var occurrences=days(month).stream().flatMap(d->events(d).stream()).toList();
        assertThat(occurrences).hasSize(2);
        assertThat(occurrences).allSatisfy(e->assertThat(e.get("url")).isEqualTo("https://university.example/calendar"));
        assertThat(((Map<?,?>)month.get("school")).get("manualFallback")).isEqualTo(true);
    }
    @Test void teamCalendarUsesCurrentMembershipForProjectsAndTasks() {
        var team=mock(Team.class); when(team.getId()).thenReturn(42L); when(team.getName()).thenReturn("연구팀"); when(team.getDeadline()).thenReturn(LocalDate.of(2026,12,20)); when(team.getDescription()).thenReturn("");
        var membership=new TeamMember(); membership.setTeam(team);
        when(members.findByUserIdOrderByIdDesc(7L)).thenReturn(List.of(membership));
        var task=new TeamTask(); task.setTitle("공동 작업"); task.setDueDate(LocalDate.of(2026,12,12));
        when(tasks.findByTeamIdOrderByDueDateAsc(42L)).thenReturn(List.of(task));
        var month=calendar.month("a@example.com",YearMonth.of(2026,12),"team");
        assertThat(month.get("eventCount")).isEqualTo(2);
        assertThat(days(month).stream().flatMap(d->events(d).stream())).allSatisfy(e->assertThat(e.get("url")).isEqualTo("/teams/42"));
        verify(tasks,never()).findAll();
    }
    @Test void unsupportedSchoolPreservesPersonalFallbackAndFiltersAreBounded() {
        var month=calendar.month("a@example.com",YearMonth.of(2026,12),"all");
        assertThat(((Map<?,?>)month.get("school")).get("hasSynced")).isEqualTo(false);
        assertThat(((Map<?,?>)month.get("school")).get("manualFallback")).isEqualTo(true);
        assertThat(IntegratedCalendarService.validFilter("personal")).isTrue();
        assertThat(IntegratedCalendarService.validFilter("private-url")).isFalse();
    }
    @Test void rejectsMalformedUnboundedMonthsAndUnknownFilters() throws Exception {
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup(new kr.ac.unilife.web.CalendarController(calendar,Clock.systemUTC())).build();
        for(String month:List.of("2026-99","2026-1","0000-01","2101-01","2026-12-01")) mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/calendar").principal(()->"a@example.com").param("month",month)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/calendar").principal(()->"a@example.com").param("filter","unknown")).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
    }

    @Test void fullCalendarUsesExclusiveEndForAcademicPeriodAndKstForTimedItems() {
        when(academic.schoolSummary(eq("a@example.com"),any(),any())).thenReturn(Views.map("supportStatus","ACTIVE","lastSuccessfulSyncAt","","events",List.of(Views.map("id",90L,"title","겨울 방학","startDate","2026-12-30","endDate","2027-01-02","sourceUrl","https://university.example/calendar","allDay",true))));
        var feed=calendar.feed("a@example.com",LocalDate.of(2027,1,1),LocalDate.of(2027,1,4),"school");
        assertThat(feed).hasSize(1);assertThat(feed.getFirst()).containsEntry("id","academic:90").containsEntry("start","2026-12-30").containsEntry("end","2027-01-03").containsEntry("allDay",true);
        assertThatThrownBy(()->calendar.feed("a@example.com",LocalDate.of(2026,1,1),LocalDate.of(2027,1,1),"all")).isInstanceOf(IllegalArgumentException.class);
    }

}
