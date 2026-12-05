package com.example.demo.todo.dto;

import com.example.demo.todo.model.Task;
import com.example.demo.todo.model.TaskStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
public class TaskRequest {
    private String title;
    private String description;
    private LocalDateTime deadline;
    private LocalDateTime startDate;
    private Set<String> tags;
    private TaskStatus status;

    public Task toTask(String userId, String taskId) {
        return Task.builder()
                .id(taskId)
                .userId(userId)
                .title(title)
                .description(description)
                .deadline(deadline)
                .startDate(startDate)
                .tags(tags)
                .status(status)
                .build();
    }
}
