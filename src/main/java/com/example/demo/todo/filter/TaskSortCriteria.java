package com.example.demo.todo.filter;

import com.example.demo.todo.model.Task;

import java.util.Comparator;

// ASSUMPTION: tasks without a value for the sort field (e.g. no deadline) always come last.
public enum TaskSortCriteria {
    DEADLINE,
    CREATED_AT,
    TITLE;

    private static final Comparator<Task> CREATION_ORDER = Comparator.comparing(Task::getCreatedAt)
            .thenComparing(task -> task.getId().length())
            .thenComparing(Task::getId);

    public Comparator<Task> comparator(SortOrder order) {
        Comparator<Task> comparator = switch (this) {
            case DEADLINE -> Comparator.comparing(Task::getDeadline, inOrder(order));
            case CREATED_AT -> Comparator.comparing(Task::getCreatedAt, inOrder(order));
            case TITLE -> Comparator.comparing((Task task) -> task.getTitle().toLowerCase(), inOrder(order));
        };
        return comparator.thenComparing(CREATION_ORDER);
    }

    private static <T extends Comparable<T>> Comparator<T> inOrder(SortOrder order) {
        Comparator<T> natural = Comparator.naturalOrder();
        return Comparator.nullsLast(order == SortOrder.DESC ? natural.reversed() : natural);
    }
}
