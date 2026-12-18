package com.hospital.scheduling;
import java.time.LocalTime;

public record TimeRange(localTime start, LocalTime end) {
    public TimeRange {
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("Start time must be before end time");
        }
    }
}
