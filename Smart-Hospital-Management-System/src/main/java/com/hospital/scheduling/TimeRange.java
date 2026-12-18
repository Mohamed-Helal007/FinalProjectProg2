package com.hospital.scheduling;
import java.time.LocalTime;

public record TimeRange(LocalTime start, LocalTime end) {
    public TimeRange {
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("Start time must be before end time");
        }
    }
}
