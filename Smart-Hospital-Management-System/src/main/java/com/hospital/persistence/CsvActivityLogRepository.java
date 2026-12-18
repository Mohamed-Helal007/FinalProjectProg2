package com.hospital.persistence;

import com.hospital.reporting.ActivityLogEntry;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.*;

public final class CsvActivityLogRepository extends AbstractCsvRepository<ActivityLogEntry, String> {

    public CsvActivityLogRepository(Path filePath) {
        super(filePath);
    }

    public CsvActivityLogRepository(Path filePath, CsvCodec codec, boolean loadOnInit) {
        super(filePath, codec, loadOnInit);
    }

    @Override
    protected List<String> getHeaders() {
        return List.of("logId", "eventType", "actorUserId", "summary", "occurredAt");
    }

    @Override
    protected List<String> toRow(ActivityLogEntry entry) {
        List<String> row = new ArrayList<>();
        row.add(entry.getLogId());
        row.add(entry.getEventType());
        row.add(entry.getActorUserId());
        row.add(entry.getSummary());
        row.add(String.valueOf(entry.getOccurredAt()));
        return row;
    }

    @Override
    protected ActivityLogEntry fromRow(List<String> row) {
        return new ActivityLogEntry(row.get(0), row.get(1), row.get(2), row.get(3), LocalDateTime.parse(row.get(4)));
    }
}