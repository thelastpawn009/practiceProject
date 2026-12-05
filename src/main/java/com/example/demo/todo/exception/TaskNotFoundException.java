package com.example.demo.todo.exception;

// ASSUMPTION: another user's task is reported as "not found" so its existence is not revealed.
public class TaskNotFoundException extends RuntimeException {

    public TaskNotFoundException(String userId, String taskId) {
        super("Task " + taskId + " not found for user " + userId);
    }
}
