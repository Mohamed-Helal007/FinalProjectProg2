package com.hospital.scheduling;

public interface AppointmentState {
    void checkIn(Appointment a);
    void startConsultation(Appointment a);
    void complete(Appointment a);
    void cancel(Appointment a);
    void markNoShow(Appointment a);
    AppointmentStatus getStatus();
}
