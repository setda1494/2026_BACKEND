package kr.ac.unilife.service;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import kr.ac.unilife.domain.*;

public final class Views {
    private Views() {}
    public static Map<String,Object> map(Object... pairs) {
        Map<String,Object> result=new LinkedHashMap<>();
        for(int i=0;i<pairs.length;i+=2) result.put((String)pairs[i],pairs[i+1]==null ? "" : pairs[i+1]);
        return result;
    }
    public static final List<String> DAYS=List.of("월요일","화요일","수요일","목요일","금요일","토요일","일요일");
    public static List<Map<String,Object>> options(Enum<?>[] values, Object selected) {
        return Arrays.stream(values).map(e -> map("value",e.name(),"label",switch(e){case Kind k -> k.getLabel(); case Priority p -> p.getLabel(); case Progress p -> p.getLabel(); default -> e.name();},"selected",e.equals(selected))).toList();
    }
    public static Map<String,Object> course(Course c) {
        return map("id",c.getId(),"title",c.getTitle(),"dayOfWeek",c.getDayOfWeek(),"dayName",DAYS.get(c.getDayOfWeek()-1),
            "startsAt",c.getStartsAt().format(DateTimeFormatter.ofPattern("HH:mm")),"endsAt",c.getEndsAt().format(DateTimeFormatter.ofPattern("HH:mm")),"location",c.getLocation());
    }
    public static Map<String,Object> item(WorkItem i,Clock clock) {
        LocalDateTime now=LocalDateTime.now(clock); boolean active=i.getStatus()!=Progress.DONE;
        return map("id",i.getId(),"title",i.getTitle(),"kind",i.getKind().name(),"kindLabel",i.getKind().getLabel(),
            "dueAt",i.getDueAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")),"dueLabel",i.getDueAt().format(DateTimeFormatter.ofPattern("MM.dd HH:mm")),
            "priority",i.getPriority().name(),"priorityLabel",i.getPriority().getLabel(),"status",i.getStatus().name(),"statusLabel",i.getStatus().getLabel(),
            "notes",i.getNotes(),"courseId",i.getCourse()==null ? "" : i.getCourse().getId(),"courseTitle",i.getCourse()==null ? "" : i.getCourse().getTitle(),
            "done",!active,"overdue",active&&i.getDueAt().isBefore(now),"dueSoon",active&&!i.getDueAt().isBefore(now)&&!i.getDueAt().isAfter(now.plusDays(3)));
    }
    public static Map<String,Object> task(TeamTask t) {
        return map("id",t.getId(),"title",t.getTitle(),"dueDate",t.getDueDate().toString(),"priority",t.getPriority().name(),"priorityLabel",t.getPriority().getLabel(),
            "status",t.getStatus().name(),"statusLabel",t.getStatus().getLabel(),"done",t.getStatus()==Progress.DONE,
            "assigneeId",t.getAssignee()==null ? "" : t.getAssignee().getId(),"assigneeName",t.getAssignee()==null ? "미배정" : t.getAssignee().getName());
    }
}
