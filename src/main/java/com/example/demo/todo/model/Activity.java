package com.example.demo.todo.model;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.time.LocalDateTime;

@Getter
@Builder
@ToString
public class Activity {
    private String userId;
    private String taskId;
    private ActivityType type;
    private LocalDateTime timestamp;
    private String details;
}
