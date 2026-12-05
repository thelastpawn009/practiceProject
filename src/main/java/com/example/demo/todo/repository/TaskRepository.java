package com.example.demo.todo.repository;

import com.example.demo.todo.model.Task;

import java.util.Collection;
import java.util.Optional;

public interface TaskRepository {

    void save(Task task);

    Optional<Task> findById(String userId, String taskId);

    Collection<Task> findAllByUser(String userId);
}
