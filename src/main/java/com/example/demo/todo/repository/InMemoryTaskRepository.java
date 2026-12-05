package com.example.demo.todo.repository;

import com.example.demo.todo.model.Task;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryTaskRepository implements TaskRepository {

    private final Map<String, Map<String, Task>> tasksByUser = new ConcurrentHashMap<>();

    @Override
    public void save(Task task) {
        tasksByUser.computeIfAbsent(task.getUserId(), user -> new ConcurrentHashMap<>()).put(task.getId(), task);
    }

    @Override
    public Optional<Task> findById(String userId, String taskId) {
        return Optional.ofNullable(tasksByUser.getOrDefault(userId, Map.of()).get(taskId));
    }

    @Override
    public Collection<Task> findAllByUser(String userId) {
        return List.copyOf(tasksByUser.getOrDefault(userId, Map.of()).values());
    }
}
