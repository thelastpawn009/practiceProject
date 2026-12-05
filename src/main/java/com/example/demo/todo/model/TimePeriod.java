package com.example.demo.todo.model;

import lombok.Getter;
import lombok.ToString;

import java.time.LocalDateTime;

// ASSUMPTION: start is inclusive, end is exclusive; a null bound means open-ended.
@Getter
@ToString
public class TimePeriod {
    private final LocalDateTime from;
    private final LocalDateTime to;

    public TimePeriod(LocalDateTime from, LocalDateTime to) {
        if (from != null && to != null && to.isBefore(from)) {
            throw new IllegalArgumentException("End of period is before its start");
        }
        this.from = from;
        this.to = to;
    }

    public static TimePeriod between(LocalDateTime from, LocalDateTime to) {
        return new TimePeriod(from, to);
    }

    public static TimePeriod since(LocalDateTime from) {
        return new TimePeriod(from, null);
    }

    public static TimePeriod allTime() {
        return new TimePeriod(null, null);
    }

    public boolean contains(LocalDateTime time) {
        return (from == null || !time.isBefore(from)) && (to == null || time.isBefore(to));
    }
}
