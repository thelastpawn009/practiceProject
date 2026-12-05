package com.example.demo.todo.service;

import com.example.demo.todo.filter.SortOrder;
import com.example.demo.todo.filter.TaskFilter;
import com.example.demo.todo.filter.TaskSortCriteria;
import com.example.demo.todo.model.Activity;
import com.example.demo.todo.model.Statistics;
import com.example.demo.todo.model.Task;
import com.example.demo.todo.model.TimePeriod;

import java.util.List;

// ASSUMPTION: every operation is scoped to a userId (the spec's getTask(taskId)/removeTask(taskId)
// take only an id), so users can only see and change their own tasks.
public interface TodoService {

    Task addTask(Task task);

    Task getTask(String userId, String taskId);

    // ASSUMPTION: setting status COMPLETED or REMOVED through modifyTask completes/removes the task.
    Task modifyTask(Task task);

    Task completeTask(String userId, String taskId);

    void removeTask(String userId, String taskId);

    List<Task> listTasks(String userId, TaskFilter filter, TaskSortCriteria sortBy, SortOrder order);

    Statistics getStatistics(String userId, TimePeriod period);

    List<Activity> getActivityLog(String userId, TimePeriod period);

    default List<Task> listTasks(String userId) {
        return listTasks(userId, TaskFilter.none(), TaskSortCriteria.DEADLINE, SortOrder.ASC);
    }

    default List<Task> listTasks(String userId, TaskFilter filter) {
        return listTasks(userId, filter, TaskSortCriteria.DEADLINE, SortOrder.ASC);
    }

    default Statistics getStatistics(String userId) {
        return getStatistics(userId, TimePeriod.allTime());
    }

    default List<Activity> getActivityLog(String userId) {
        return getActivityLog(userId, TimePeriod.allTime());
    }
}
