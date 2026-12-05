package com.example.demo.todo.model;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.Set;

// ASSUMPTION: id, status and timestamps are set by the service; client-supplied values are ignored.
// ASSUMPTION: startDate is when the task appears on the TODO list (null = immediately).
@Getter
@Builder(toBuilder = true)
@ToString
public class Task {
    private String id;
    private String userId;
    private String title;
    private String description;
    private LocalDateTime deadline;
    private LocalDateTime startDate;
    @Builder.Default
    private Set<String> tags = Set.of();
    @Builder.Default
    private TaskStatus status = TaskStatus.PENDING;
    private LocalDateTime createdAt;
    private LocalDateTime closedAt;

    public boolean isOpen() {
        return status == TaskStatus.PENDING;
    }

    public boolean isScheduledAt(LocalDateTime now) {
        return startDate != null && startDate.isAfter(now);
    }

    public boolean isOverdueAt(LocalDateTime now) {
        return isOpen() && deadline != null && deadline.isBefore(now);
    }

    // ASSUMPTION: "spilled over" = deadline has passed and the task was still open at the deadline
    // (still pending, completed late, or removed after the deadline).
    public boolean isSpilledOverAt(LocalDateTime now) {
        return deadline != null && deadline.isBefore(now)
                && (closedAt == null || closedAt.isAfter(deadline));
    }
}
