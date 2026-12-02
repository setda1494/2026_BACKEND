package kr.ac.unilife;

import java.time.*;
import java.util.*;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.*;
import kr.ac.unilife.web.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class DashboardLayeringTest {
    @Test void serviceKeepsDueAssignedUnfinishedTasksWithCurrentMembership() {
        var accounts=mock(AccountService.class);var tasks=mock(TaskRepository.class);var members=mock(MemberRepository.class);
        var user=mock(AppUser.class);when(user.getId()).thenReturn(7L);when(accounts.current("student@example.com")).thenReturn(user);
        var today=LocalDate.of(2026,12,2);
        var team=mock(Team.class);when(team.getId()).thenReturn(42L);
        var leftTeam=mock(Team.class);when(leftTeam.getId()).thenReturn(99L);
        when(members.existsByTeamIdAndUserId(42L,7L)).thenReturn(true);
        when(members.existsByTeamIdAndUserId(99L,7L)).thenReturn(false);
        when(tasks.findByAssigneeIdOrderByDueDateAsc(7L)).thenReturn(List.of(
            task(team,"지난 마감",today.minusDays(1),Progress.PLANNED),task(team,"오늘",today,Progress.PLANNED),
            task(team,"내일",today.plusDays(1),Progress.PLANNED),task(team,"완료",today,Progress.DONE),
            task(leftTeam,"탈퇴한 팀",today,Progress.PLANNED)));
        var service=new TeamService(accounts,mock(TeamRepository.class),members,tasks,mock(ChatRepository.class),mock(TeamActivityRepository.class),Clock.systemUTC(),mock(StudyPlanService.class));
        var result=service.dashboardTasks("student@example.com",today);
        assertThat(result).containsExactly(Views.map("title","지난 마감","url","/teams/42"),Views.map("title","오늘","url","/teams/42"));
        verify(tasks).findByAssigneeIdOrderByDueDateAsc(7L);verify(tasks,never()).findAll();
    }
    @Test void controllersDoNotHoldSpringDataRepositories() {
        for(var type:List.of(AuthController.class,CalendarController.class,SourceController.class,TeamController.class,
            RecoveryController.class,DashboardController.class,RecommendationController.class,ChatController.class,
            PlannerController.class,NotificationController.class,EnhancementController.class,UniversityCatalogController.class,TokenAuthController.class)) {
            assertThat(Arrays.stream(type.getDeclaredFields()).map(java.lang.reflect.Field::getType))
                .noneMatch(org.springframework.data.repository.Repository.class::isAssignableFrom);
        }
    }
    private static TeamTask task(Team team,String title,LocalDate due,Progress status) {
        var task=new TeamTask();task.setTeam(team);task.setTitle(title);task.setDueDate(due);task.setStatus(status);return task;
    }
}
