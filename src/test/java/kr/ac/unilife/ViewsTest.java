package kr.ac.unilife;

import java.time.*;
import kr.ac.unilife.domain.*;
import kr.ac.unilife.service.Views;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class ViewsTest {
    private final Clock clock=Clock.fixed(Instant.parse("2026-11-08T01:00:00Z"),ZoneId.of("Asia/Seoul"));
    private WorkItem item(LocalDateTime due,Progress status) {
        WorkItem i=new WorkItem(); i.setTitle("기한 검증"); i.setDueAt(due); i.setKind(Kind.TODO); i.setStatus(status); i.setPriority(Priority.NORMAL); i.setNotes(""); return i;
    }
    @Test void soonIncludesExactThreeDayBoundaryButExcludesLaterItems() {
        assertThat(Views.item(item(LocalDateTime.of(2026,11,11,10,0),Progress.PLANNED),clock)).containsEntry("dueSoon",true).containsEntry("overdue",false);
        assertThat(Views.item(item(LocalDateTime.of(2026,11,11,10,1),Progress.PLANNED),clock)).containsEntry("dueSoon",false);
    }
    @Test void overdueUsesConfiguredTimezoneAndExcludesCompletedItems() {
        assertThat(Views.item(item(LocalDateTime.of(2026,11,8,9,59),Progress.IN_PROGRESS),clock)).containsEntry("overdue",true).containsEntry("dueSoon",false);
        assertThat(Views.item(item(LocalDateTime.of(2026,11,8,9,59),Progress.DONE),clock)).containsEntry("overdue",false).containsEntry("done",true);
    }
    @Test void emptyAssigneeDisplaysUnassignedAndSelectionMatchesExistingStatus() {
        TeamTask task=new TeamTask(); task.setTitle("작업"); task.setDueDate(LocalDate.of(2026,11,10)); task.setPriority(Priority.HIGH); task.setStatus(Progress.PLANNED);
        assertThat(Views.task(task)).containsEntry("assigneeName","미배정").containsEntry("assigneeId","");
        var choices=Views.options(Progress.values(),Progress.IN_PROGRESS);
        assertThat(choices.stream().filter(c -> Boolean.TRUE.equals(c.get("selected"))).toList()).hasSize(1);
        assertThat(choices.get(1)).containsEntry("selected",true).containsEntry("value","IN_PROGRESS");
    }
}
