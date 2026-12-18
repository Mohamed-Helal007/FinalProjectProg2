package com.hospital.reporting;

import com.hospital.core.Identifiable;

import java.time.LocalDateTime;

public class ActivityLogEntry implements Identifiable<String> {
    private final String logId;
    private final String eventType;
    private final String actorUserId;
    private final String summary;
    private final LocalDateTime occurredAt;

    public ActivityLogEntry(String logId, String eventType, String actorUserId, String summary, LocalDateTime occurredAt) {
        this.logId = logId;
        this.eventType = eventType;
        this.actorUserId = actorUserId;
        this.summary = summary;
        this.occurredAt = occurredAt;
    }

    @Override
    public String getId() {
        return logId;
    }

    public String getLogId() {
        return logId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getActorUserId() {
        return actorUserId;
    }

    public String getSummary() {
        return summary;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }
}
