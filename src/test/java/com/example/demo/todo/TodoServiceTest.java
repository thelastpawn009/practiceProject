package com.example.demo.todo;

import com.example.demo.todo.exception.IllegalTaskStateException;
import com.example.demo.todo.exception.InvalidTaskException;
import com.example.demo.todo.exception.TaskNotFoundException;
import com.example.demo.todo.filter.SortOrder;
import com.example.demo.todo.filter.TaskFilter;
import com.example.demo.todo.filter.TaskSortCriteria;
import com.example.demo.todo.model.ActivityType;
import com.example.demo.todo.model.Statistics;
import com.example.demo.todo.model.Task;
import com.example.demo.todo.model.TaskStatus;
import com.example.demo.todo.model.TimePeriod;
import com.example.demo.todo.repository.InMemoryActivityLogRepository;
import com.example.demo.todo.repository.InMemoryTaskRepository;
import com.example.demo.todo.service.TodoService;
import com.example.demo.todo.service.TodoServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TodoServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

    private TodoService service;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new TodoServiceImpl(new InMemoryTaskRepository(), new InMemoryActivityLogRepository(), fixedClock);
    }

    @Test
    void addAndGetTask() {
        Task added = add("alice", "Write report", NOW.plusDays(1), " Work ", "urgent");

        assertNotNull(added.getId());
        assertEquals(TaskStatus.PENDING, added.getStatus());
        assertEquals(Set.of("work", "urgent"), added.getTags());
        assertEquals(added, service.getTask("alice", added.getId()));
    }

    @Test
    void modifyTaskUpdatesFieldsAndLogsChange() {
        Task task = add("alice", "Write report", NOW.plusDays(1));

        Task modified = service.modifyTask(task.toBuilder().title("Write final report").build());

        assertEquals("Write final report", modified.getTitle());
        assertEquals(ActivityType.MODIFIED, service.getActivityLog("alice").get(1).getType());
    }

    @Test
    void completedAndRemovedTasksLeaveTheList() {
        Task done = add("alice", "Done", null);
        Task removed = add("alice", "Removed", null);
        Task viaModify = add("alice", "Completed via modify", null);

        service.completeTask("alice", done.getId());
        service.removeTask("alice", removed.getId());
        service.modifyTask(viaModify.toBuilder().status(TaskStatus.COMPLETED).build());

        assertTrue(service.listTasks("alice").isEmpty());
        assertThrows(TaskNotFoundException.class, () -> service.getTask("alice", done.getId()));
        assertThrows(IllegalTaskStateException.class, () -> service.modifyTask(done.toBuilder().title("again").build()));
    }

    @Test
    void usersCannotAccessEachOthersTasks() {
        Task alices = add("alice", "Alice's task", null);

        assertThrows(TaskNotFoundException.class, () -> service.getTask("bob", alices.getId()));
        assertThrows(TaskNotFoundException.class, () -> service.removeTask("bob", alices.getId()));
        assertTrue(service.listTasks("bob").isEmpty());
    }

    @Test
    void futureTaskIsHiddenUntilRequested() {
        Task future = service.addTask(Task.builder().userId("alice").title("Future").startDate(NOW.plusDays(2)).build());
        TaskFilter includeScheduled = TaskFilter.builder().visibility(TaskFilter.Visibility.INCLUDE_SCHEDULED).build();

        assertTrue(service.listTasks("alice").isEmpty());
        assertEquals(List.of(future), service.listTasks("alice", includeScheduled));
    }

    @Test
    void listTasksFiltersAndSorts() {
        Task a = add("alice", "A", NOW.plusDays(5), "work");
        Task b = add("alice", "B", NOW.plusDays(3), "work");
        Task c = add("alice", "C", null, "work");
        add("alice", "D", NOW.plusDays(1), "personal");

        TaskFilter work = TaskFilter.builder().tags(Set.of("work")).build();
        assertEquals(List.of(b, a, c), service.listTasks("alice", work, TaskSortCriteria.DEADLINE, SortOrder.ASC));
        assertEquals(List.of(a, b, c), service.listTasks("alice", work, TaskSortCriteria.DEADLINE, SortOrder.DESC));
    }

    @Test
    void activityLogAndStatisticsForPeriod() {
        Task done = add("alice", "Done", NOW.plusDays(1));
        add("alice", "Open", NOW.plusDays(2));
        service.completeTask("alice", done.getId());

        TimePeriod today = TimePeriod.between(NOW, NOW.plusDays(1));
        TimePeriod tomorrow = TimePeriod.between(NOW.plusDays(1), NOW.plusDays(2));

        assertEquals(3, service.getActivityLog("alice", today).size());
        assertTrue(service.getActivityLog("alice", tomorrow).isEmpty());
        assertEquals(new Statistics(2, 1, 0), service.getStatistics("alice", today));
        assertEquals(new Statistics(0, 0, 0), service.getStatistics("alice", tomorrow));
    }

    @Test
    void invalidInputIsRejected() {
        assertThrows(InvalidTaskException.class, () -> add("alice", " ", null));
        assertThrows(InvalidTaskException.class, () -> add("alice", "Past", NOW.minusMinutes(1)));
        assertThrows(IllegalArgumentException.class, () -> TimePeriod.between(NOW, NOW.minusDays(1)));
    }

    @Test
    void nullAndOptionalArgumentsAreHandled() {
        Task task = service.addTask(Task.builder().userId("alice").title("Task")
                .tags(new HashSet<>(Arrays.asList("work", null, " "))).build());

        assertEquals(Set.of("work"), task.getTags());
        assertEquals(List.of(task), service.listTasks("alice", null, null, null));
        assertEquals(service.getStatistics("alice"), service.getStatistics("alice", null));
        assertEquals(1, service.getActivityLog("alice", null).size());
        assertTrue(service.listTasks("unknown-user").isEmpty());
        assertThrows(InvalidTaskException.class, () -> service.getTask(null, task.getId()));
        assertThrows(InvalidTaskException.class, () -> service.completeTask("alice", null));
        assertThrows(InvalidTaskException.class, () -> service.addTask(null));
    }

    private Task add(String userId, String title, LocalDateTime deadline, String... tags) {
        return service.addTask(Task.builder().userId(userId).title(title).deadline(deadline).tags(Set.of(tags)).build());
    }
}
