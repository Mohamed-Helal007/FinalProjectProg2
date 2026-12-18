package com.hospital.scheduling;
import com.hospital.core.BaseEntity;
import java.time.LocalDateTime;

public class Appointment extends BaseEntity {
    private final String patientId, doctorId, departmentId;
    private LocalDateTime dateTime;
    private final int durationMinutes;
    private AppointmentState state;

    public Appointment(String id, String patientId, String doctorId, String departmentId,
                       LocalDateTime dateTime, int durationMinutes, AppointmentStatus status) {
        super(id);
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.departmentId = departmentId;
        this.dateTime = dateTime;
        this.durationMinutes = durationMinutes;
        this.state = stateFor(status);
    }

    private static AppointmentState stateFor(AppointmentStatus s) {
        return switch (s) {
            case BOOKED -> new BookedState();
            case CHECKED_IN -> new CheckedInState();
            case IN_PROGRESS -> new InProgressState();
            case COMPLETED -> new CompletedState();
            case CANCELLED -> new CancelledState();
            case NO_SHOW -> new NoShowState();
        };
    }

    public void checkIn() { state.checkIn(this); }
    public void startConsultation() { state.startConsultation(this); }
    public void complete() { state.complete(this); }
    public void cancel() { state.cancel(this); }
    public void markNoShow() { state.markNoShow(this); }

    void setState(AppointmentState next) { state = next; touch(); }
    void restore(AppointmentStatus status) { state = stateFor(status); }
    void setDateTime(LocalDateTime newTime) { dateTime = newTime; touch(); }

    public boolean occupiesSlot() {
        return getStatus() != AppointmentStatus.CANCELLED && getStatus() != AppointmentStatus.NO_SHOW;
    }

    public boolean overlaps(LocalDateTime start, int minutes) {
        return dateTime.isBefore(start.plusMinutes(minutes)) && start.isBefore(dateTime.plusMinutes(durationMinutes));
    }

    public String getPatientId() { return patientId; }
    public String getDoctorId() { return doctorId; }
    public String getDepartmentId() { return departmentId; }
    public LocalDateTime getDateTime() { return dateTime; }
    public int getDurationMinutes() { return durationMinutes; }
    public AppointmentStatus getStatus() { return state.getStatus(); }
}
