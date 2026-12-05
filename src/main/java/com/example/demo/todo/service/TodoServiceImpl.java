package com.example.demo.todo.service;

import com.example.demo.todo.exception.IllegalTaskStateException;
import com.example.demo.todo.exception.InvalidTaskException;
import com.example.demo.todo.exception.TaskNotFoundException;
import com.example.demo.todo.filter.SortOrder;
import com.example.demo.todo.filter.TaskFilter;
import com.example.demo.todo.filter.TaskSortCriteria;
import com.example.demo.todo.model.Activity;
import com.example.demo.todo.model.ActivityType;
import com.example.demo.todo.model.Statistics;
import com.example.demo.todo.model.Task;
import com.example.demo.todo.model.TaskStatus;
import com.example.demo.todo.model.TimePeriod;
import com.example.demo.todo.repository.ActivityLogRepository;
import com.example.demo.todo.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TodoServiceImpl implements TodoService {

    private final TaskRepository taskRepository;
    private final ActivityLogRepository activityLogRepository;
    private final Clock clock;

    private final AtomicLong idSequence = new AtomicLong();
    private final Map<String, Object> userLocks = new ConcurrentHashMap<>();

    @Override
    public Task addTask(Task task) {
        validate(task);
        synchronized (lockFor(task.getUserId())) {
            LocalDateTime now = now();
            // ASSUMPTION: a new task cannot have a deadline in the past.
            if (task.getDeadline() != null && task.getDeadline().isBefore(now)) {
                throw invalid("Deadline is in the past");
            }
            Task created = task.toBuilder()
                    .id("T-" + idSequence.incrementAndGet())
                    .tags(normalizeTags(task.getTags()))
                    .status(TaskStatus.PENDING)
                    .createdAt(now)
                    .closedAt(null)
                    .build();
            taskRepository.save(created);
            record(created, ActivityType.ADDED, now, "Added '" + created.getTitle() + "'");
            log.info("User {} added task {}", created.getUserId(), created.getId());
            return created;
        }
    }

    @Override
    public Task getTask(String userId, String taskId) {
        requireIds(userId, taskId);
        return taskRepository.findById(userId, taskId)
                .filter(task -> task.getStatus() == TaskStatus.PENDING)
                .orElseThrow(() -> notFound(userId, taskId));
    }

    @Override
    public Task modifyTask(Task task) {
        validate(task);
        requireIds(task.getUserId(), task.getId());
        synchronized (lockFor(task.getUserId())) {
            LocalDateTime now = now();
            Task current = findOpenTask(task.getUserId(), task.getId());

            if (task.getStatus() == TaskStatus.COMPLETED || task.getStatus() == TaskStatus.REMOVED) {
                return close(current, task.getStatus(), now);
            }

            // ASSUMPTION: a deadline can be changed, but not after it has passed (so a missed deadline can't be hidden).
            boolean deadlineChanged = !Objects.equals(current.getDeadline(), task.getDeadline());
            if (deadlineChanged && current.getDeadline() != null && current.getDeadline().isBefore(now)) {
                throw illegalState("Deadline of " + current.getId() + " has already passed");
            }
            if (deadlineChanged && task.getDeadline() != null && task.getDeadline().isBefore(now)) {
                throw invalid("Deadline is in the past");
            }

            Set<String> tags = normalizeTags(task.getTags());
            List<String> changes = new ArrayList<>();
            addChange(changes, "title", current.getTitle(), task.getTitle());
            addChange(changes, "description", current.getDescription(), task.getDescription());
            addChange(changes, "deadline", current.getDeadline(), task.getDeadline());
            addChange(changes, "startDate", current.getStartDate(), task.getStartDate());
            addChange(changes, "tags", current.getTags(), tags);
            if (changes.isEmpty()) {
                return current;
            }

            Task modified = current.toBuilder()
                    .title(task.getTitle())
                    .description(task.getDescription())
                    .deadline(task.getDeadline())
                    .startDate(task.getStartDate())
                    .tags(tags)
                    .build();
            taskRepository.save(modified);
            record(modified, ActivityType.MODIFIED, now, String.join(", ", changes));
            log.info("User {} modified task {}: {}", modified.getUserId(), modified.getId(), changes);
            return modified;
        }
    }

    @Override
    public Task completeTask(String userId, String taskId) {
        requireIds(userId, taskId);
        synchronized (lockFor(userId)) {
            return close(findOpenTask(userId, taskId), TaskStatus.COMPLETED, now());
        }
    }

    @Override
    public void removeTask(String userId, String taskId) {
        requireIds(userId, taskId);
        synchronized (lockFor(userId)) {
            close(findOpenTask(userId, taskId), TaskStatus.REMOVED, now());
        }
    }

    @Override
    public List<Task> listTasks(String userId, TaskFilter filter, TaskSortCriteria sortBy, SortOrder order) {
        requireUserId(userId);
        TaskFilter effectiveFilter = filter != null ? filter : TaskFilter.none();
        TaskSortCriteria effectiveSort = sortBy != null ? sortBy : TaskSortCriteria.DEADLINE;
        SortOrder effectiveOrder = order != null ? order : SortOrder.ASC;
        LocalDateTime now = now();
        return taskRepository.findAllByUser(userId).stream()
                .filter(task -> task.getStatus() == TaskStatus.PENDING)
                .filter(task -> effectiveFilter.matches(task, now))
                .sorted(effectiveSort.comparator(effectiveOrder))
                .toList();
    }

    // ASSUMPTION: added/completed count activities in the period; spilled over counts tasks whose deadline is in the period.
    // ASSUMPTION: a null period means all time.
    @Override
    public Statistics getStatistics(String userId, TimePeriod timePeriod) {
        requireUserId(userId);
        TimePeriod period = timePeriod != null ? timePeriod : TimePeriod.allTime();
        synchronized (lockFor(userId)) {
            List<Activity> activities = activityLogRepository.findByUser(userId, period);
            long added = activities.stream().filter(a -> a.getType() == ActivityType.ADDED).count();
            long completed = activities.stream().filter(a -> a.getType() == ActivityType.COMPLETED).count();

            LocalDateTime now = now();
            long spilledOver = taskRepository.findAllByUser(userId).stream()
                    .filter(task -> task.getDeadline() != null && period.contains(task.getDeadline()))
                    .filter(task -> task.isSpilledOverAt(now))
                    .count();
            return new Statistics(added, completed, spilledOver);
        }
    }

    @Override
    public List<Activity> getActivityLog(String userId, TimePeriod period) {
        requireUserId(userId);
        return activityLogRepository.findByUser(userId, period != null ? period : TimePeriod.allTime());
    }

    private Task close(Task task, TaskStatus status, LocalDateTime now) {
        Task closed = task.toBuilder().status(status).closedAt(now).build();
        taskRepository.save(closed);
        ActivityType type = status == TaskStatus.COMPLETED ? ActivityType.COMPLETED : ActivityType.REMOVED;
        record(closed, type, now, type + " '" + closed.getTitle() + "'");
        log.info("User {} {} task {}", closed.getUserId(), type, closed.getId());
        return closed;
    }

    private Task findOpenTask(String userId, String taskId) {
        Task task = taskRepository.findById(userId, taskId).orElseThrow(() -> notFound(userId, taskId));
        if (task.getStatus() != TaskStatus.PENDING) {
            throw illegalState("Task " + taskId + " is already " + task.getStatus());
        }
        return task;
    }

    private void validate(Task task) {
        if (task == null) {
            throw invalid("Task is required");
        }
        requireUserId(task.getUserId());
        if (task.getTitle() == null || task.getTitle().isBlank()) {
            throw invalid("Title is required");
        }
        // ASSUMPTION: a task cannot be due before it appears on the list.
        if (task.getDeadline() != null && task.getStartDate() != null && task.getDeadline().isBefore(task.getStartDate())) {
            throw invalid("Deadline is before start date");
        }
    }

    private void requireUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            throw invalid("userId is required");
        }
    }

    private void requireIds(String userId, String taskId) {
        requireUserId(userId);
        if (taskId == null || taskId.isBlank()) {
            throw invalid("taskId is required");
        }
    }

    private void record(Task task, ActivityType type, LocalDateTime at, String details) {
        activityLogRepository.append(Activity.builder()
                .userId(task.getUserId())
                .taskId(task.getId())
                .type(type)
                .timestamp(at)
                .details(details)
                .build());
    }

    // ASSUMPTION: tags are case-insensitive (stored trimmed and lower-cased).
    private static Set<String> normalizeTags(Set<String> tags) {
        if (tags == null) {
            return Set.of();
        }
        return tags.stream()
                .filter(tag -> tag != null && !tag.isBlank())
                .map(tag -> tag.trim().toLowerCase())
                .collect(Collectors.toUnmodifiableSet());
    }

    private static void addChange(List<String> changes, String field, Object before, Object after) {
        if (!Objects.equals(before, after)) {
            changes.add(field + ": " + before + " -> " + after);
        }
    }

    private InvalidTaskException invalid(String message) {
        log.warn("Rejected: {}", message);
        return new InvalidTaskException(message);
    }

    private IllegalTaskStateException illegalState(String message) {
        log.warn("Rejected: {}", message);
        return new IllegalTaskStateException(message);
    }

    private TaskNotFoundException notFound(String userId, String taskId) {
        log.warn("Rejected: task {} not found for user {}", taskId, userId);
        return new TaskNotFoundException(userId, taskId);
    }

    private Object lockFor(String userId) {
        return userLocks.computeIfAbsent(userId, id -> new Object());
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
