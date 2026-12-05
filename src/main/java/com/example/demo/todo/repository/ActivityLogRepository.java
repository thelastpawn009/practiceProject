package com.example.demo.todo.repository;

import com.example.demo.todo.model.Activity;
import com.example.demo.todo.model.TimePeriod;

import java.util.List;

public interface ActivityLogRepository {

    void append(Activity activity);

    List<Activity> findByUser(String userId, TimePeriod period);
}
