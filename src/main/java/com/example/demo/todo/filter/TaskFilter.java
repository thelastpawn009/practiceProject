package com.example.demo.todo.filter;

import com.example.demo.todo.model.Task;
import com.example.demo.todo.model.TimePeriod;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Set;

// ASSUMPTION: future (scheduled) tasks are hidden unless the filter asks for them.
@Getter
@Builder
public class TaskFilter {

    public enum Visibility { ACTIVE_ONLY, INCLUDE_SCHEDULED, SCHEDULED_ONLY }

    private Set<String> tags;
    private TimePeriod deadlineWithin;
    private boolean overdueOnly;
    @Builder.Default
    private Visibility visibility = Visibility.ACTIVE_ONLY;

    public static TaskFilter none() {
        return TaskFilter.builder().build();
    }

    public boolean matches(Task task, LocalDateTime now) {
        boolean scheduled = task.isScheduledAt(now);
        if (visibility == Visibility.ACTIVE_ONLY && scheduled) {
            return false;
        }
        if (visibility == Visibility.SCHEDULED_ONLY && !scheduled) {
            return false;
        }
        if (tags != null && !tags.isEmpty()
                && tags.stream().filter(tag -> tag != null).map(tag -> tag.trim().toLowerCase()).noneMatch(task.getTags()::contains)) {
            return false;
        }
        if (deadlineWithin != null
                && (task.getDeadline() == null || !deadlineWithin.contains(task.getDeadline()))) {
            return false;
        }
        return !overdueOnly || task.isOverdueAt(now);
    }
}
