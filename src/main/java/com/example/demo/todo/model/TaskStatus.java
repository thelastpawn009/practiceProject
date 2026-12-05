package com.example.demo.todo.model;

// ASSUMPTION: completed/removed tasks leave the TODO list but are kept in memory for statistics.
public enum TaskStatus {
    PENDING,
    COMPLETED,
    REMOVED
}
