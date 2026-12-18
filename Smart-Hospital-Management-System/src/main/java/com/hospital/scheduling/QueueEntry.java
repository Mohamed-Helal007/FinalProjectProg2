package com.hospital.scheduling;

import com.hospital.core.BaseEntity;
import com.hospital.exception.InvalidStateTransitionException;
import java.time.LocalDateTime;

public class QueueEntry extends BaseEntity {
    private final String patientId, doctorId, appointmentId;
    private final QueuePriority priority;
    private QueueStatus status;
    private final LocalDateTime checkInTime;
    private int noResponseCount;

    public QueueEntry(String tokenId, String patientId, String doctorId, String appointmentId,
                      QueuePriority priority, QueueStatus status, LocalDateTime checkInTime, int noResponseCount) {
        super(tokenId);
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.appointmentId = appointmentId;
        this.priority = priority;
        this.status = status;
        this.checkInTime = checkInTime;
        this.noResponseCount = noResponseCount;
    }

    void moveTo(QueueStatus expected, QueueStatus next) {
        if (status != expected) {
            throw new InvalidStateTransitionException("Token " + getId() + " is " + status + ", expected " + expected);
        }
        status = next;
        touch();
    }

    void recordNoResponse(QueueStatus next) {
        moveTo(QueueStatus.CALLED, next);
        noResponseCount++;
    }

    void restore(QueueStatus oldStatus, int oldCount) { status = oldStatus; noResponseCount = oldCount; }

    public String getTokenId() { return getId(); }
    public String getPatientId() { return patientId; }
    public String getDoctorId() { return doctorId; }
    public String getAppointmentId() { return appointmentId; }
    public QueuePriority getPriority() { return priority; }
    public QueueStatus getStatus() { return status; }
    public LocalDateTime getCheckInTime() { return checkInTime; }
    public int getNoResponseCount() { return noResponseCount; }
}
