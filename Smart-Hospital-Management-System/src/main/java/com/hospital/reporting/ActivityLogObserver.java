package com.hospital.reporting;

import com.hospital.clinical.event.DomainEventListener;
import com.hospital.clinical.event.HospitalEvent;
import com.hospital.persistence.Repository;

public final class ActivityLogObserver implements DomainEventListener<HospitalEvent> {
    private final Repository<ActivityLogEntry, String> logRepository;
    private int sequence;

    public ActivityLogObserver(Repository<ActivityLogEntry, String> logRepository) {
        this.logRepository = logRepository;
        this.sequence = logRepository.findAll().size();
    }

    @Override
    public void onEvent(HospitalEvent event) {
        sequence++;
        String logId = "LOG-" + String.format("%04d", sequence);
        logRepository.save(new ActivityLogEntry(logId, event.getEventType(), "SYSTEM", event.getSummary(), event.getOccurredAt()));
    }

    @Override
    public Class<HospitalEvent> getEventType() {
        return HospitalEvent.class;
    }
}
