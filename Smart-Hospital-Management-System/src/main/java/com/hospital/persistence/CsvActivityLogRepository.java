package com.hospital.persistence;

import com.hospital.reporting.ActivityLogEntry;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.*;

public final class CsvActivityLogRepository extends AbstractCsvRepository<ActivityLogEntry, String> {
    public CsvActivityLogRepository(Path filePath, CsvCodec codec) {
        super(filePath, codec);
    }

    public CsvActivityLogRepository(String filePath, CsvCodec codec) {
        this(Path.of(filePath), codec);
    }

    @Override
    public List<String> toRow(ActivityLogEntry entry) {
        List<String> row = new ArrayList<>();
        row.add(entry.getLogId());
        row.add(entry.getEventType());
        row.add(entry.getActorUserId());
        row.add(entry.getSummary());
        row.add(String.valueOf(entry.getOccurredAt()));
        return row;
    }

    @Override
    public ActivityLogEntry fromRow(List<String> row) {
        return new ActivityLogEntry(row.get(0), row.get(1), row.get(2), row.get(3), LocalDateTime.parse(row.get(4)));
    }
}
