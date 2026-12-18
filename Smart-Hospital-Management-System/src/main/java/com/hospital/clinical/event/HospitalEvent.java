package com.hospital.clinical.event;
import java.time.LocalDateTime;
public interface HospitalEvent {
    String getEventType();
    LocalDateTime getOccurredAt();
    String getSummary();
}
