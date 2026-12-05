package com.example.demo.todo.repository;

import com.example.demo.todo.model.Activity;
import com.example.demo.todo.model.TimePeriod;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Repository
public class InMemoryActivityLogRepository implements ActivityLogRepository {

    private final Map<String, List<Activity>> activitiesByUser = new ConcurrentHashMap<>();

    @Override
    public void append(Activity activity) {
        activitiesByUser.computeIfAbsent(activity.getUserId(), user -> new CopyOnWriteArrayList<>()).add(activity);
    }

    @Override
    public List<Activity> findByUser(String userId, TimePeriod period) {
        return activitiesByUser.getOrDefault(userId, List.of()).stream()
                .filter(activity -> period.contains(activity.getTimestamp()))
                .toList();
    }
}
