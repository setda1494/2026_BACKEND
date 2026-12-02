package kr.ac.unilife.web;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.*;
import java.util.Locale;
import kr.ac.unilife.domain.*;

public final class Forms {
    private Forms() {}
    public record Register(@NotBlank @Email @Size(max=254) String email,
        @NotBlank @Size(min=10,max=72) String password, @NotBlank @Size(max=50) String name, @Positive Long universityId) {
        public Register(String email,String password,String name) { this(email,password,name,null); }
        public Register { email=email==null ? null : email.trim().toLowerCase(Locale.ROOT); name=name==null ? null : name.trim(); }
    }
    public record Profile(@NotBlank @Size(max=50) String name, @Positive Long universityId) {
        public Profile(String name) { this(name,null); }
        public Profile { name=name==null?null:name.trim(); }
    }
    public record CourseForm(@NotBlank @Size(max=120) String title, @Min(1) @Max(7) int dayOfWeek,
        @NotNull @DateTimeFormat(iso=DateTimeFormat.ISO.TIME) LocalTime startsAt,
        @NotNull @DateTimeFormat(iso=DateTimeFormat.ISO.TIME) LocalTime endsAt,
        @Size(max=120) String location) {}
    public record ItemForm(@NotNull Kind kind, @NotBlank @Size(max=120) String title,
        @NotNull @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueAt,
        @NotNull Priority priority, @NotNull Progress status, Long courseId, @Size(max=2000) String notes) {}
    public record TeamForm(@NotBlank @Size(max=120) String name,
        @NotNull @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate deadline,
        @Size(max=2000) String description) {}
    public record TaskForm(@NotBlank @Size(max=120) String title,
        @NotNull @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate dueDate,
        @NotNull Priority priority, @NotNull Progress status, Long assigneeId) {}
    public record Join(@NotBlank @Size(max=64) String code) {}
}
