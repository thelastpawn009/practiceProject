package com.example.demo.todo.controller;

import com.example.demo.todo.dto.TaskRequest;
import com.example.demo.todo.filter.SortOrder;
import com.example.demo.todo.filter.TaskFilter;
import com.example.demo.todo.filter.TaskSortCriteria;
import com.example.demo.todo.model.Activity;
import com.example.demo.todo.model.Statistics;
import com.example.demo.todo.model.Task;
import com.example.demo.todo.model.TimePeriod;
import com.example.demo.todo.service.TodoService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME;

// ASSUMPTION: the user is identified by the userId in the path (no authentication).
@RestController
@RequestMapping("/users/{userId}")
@RequiredArgsConstructor
public class TodoController {

    private final TodoService todoService;

    @PostMapping("/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public Task addTask(@PathVariable String userId, @RequestBody TaskRequest request) {
        return todoService.addTask(request.toTask(userId, null));
    }

    @GetMapping("/tasks/{taskId}")
    public Task getTask(@PathVariable String userId, @PathVariable String taskId) {
        return todoService.getTask(userId, taskId);
    }

    // ASSUMPTION: PUT replaces all editable fields; sending status COMPLETED or REMOVED completes/removes the task.
    @PutMapping("/tasks/{taskId}")
    public Task modifyTask(@PathVariable String userId, @PathVariable String taskId, @RequestBody TaskRequest request) {
        return todoService.modifyTask(request.toTask(userId, taskId));
    }

    @PostMapping("/tasks/{taskId}/complete")
    public Task completeTask(@PathVariable String userId, @PathVariable String taskId) {
        return todoService.completeTask(userId, taskId);
    }

    @DeleteMapping("/tasks/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeTask(@PathVariable String userId, @PathVariable String taskId) {
        todoService.removeTask(userId, taskId);
    }

    @GetMapping("/tasks")
    public List<Task> listTasks(@PathVariable String userId,
                                @RequestParam(required = false) Set<String> tags,
                                @RequestParam(defaultValue = "ACTIVE_ONLY") TaskFilter.Visibility visibility,
                                @RequestParam(defaultValue = "false") boolean overdueOnly,
                                @RequestParam(required = false) @DateTimeFormat(iso = DATE_TIME) LocalDateTime deadlineFrom,
                                @RequestParam(required = false) @DateTimeFormat(iso = DATE_TIME) LocalDateTime deadlineTo,
                                @RequestParam(defaultValue = "DEADLINE") TaskSortCriteria sortBy,
                                @RequestParam(defaultValue = "ASC") SortOrder order) {
        TaskFilter filter = TaskFilter.builder()
                .tags(tags)
                .visibility(visibility)
                .overdueOnly(overdueOnly)
                .deadlineWithin(deadlineFrom == null && deadlineTo == null ? null : new TimePeriod(deadlineFrom, deadlineTo))
                .build();
        return todoService.listTasks(userId, filter, sortBy, order);
    }

    @GetMapping("/activity-log")
    public List<Activity> getActivityLog(@PathVariable String userId,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DATE_TIME) LocalDateTime from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DATE_TIME) LocalDateTime to) {
        return todoService.getActivityLog(userId, new TimePeriod(from, to));
    }

    @GetMapping("/statistics")
    public Statistics getStatistics(@PathVariable String userId,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DATE_TIME) LocalDateTime from,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DATE_TIME) LocalDateTime to) {
        return todoService.getStatistics(userId, new TimePeriod(from, to));
    }
}
