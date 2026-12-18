package com.hospital.scheduling;

import com.hospital.clinical.event.HospitalEvent;
import java.time.LocalDateTime;

public record SchedulingEvent(String getEventType, LocalDateTime getOccurredAt, String getSummary)
        implements HospitalEvent { }
