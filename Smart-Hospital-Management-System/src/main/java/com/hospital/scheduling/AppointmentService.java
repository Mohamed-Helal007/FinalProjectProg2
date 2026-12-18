package com.hospital.scheduling;

import java.time.*;
import java.util.List;

public interface AppointmentService {
    Appointment bookAppointment(String patientId, String doctorId, LocalDateTime dateTime);
    void reschedule(String appointmentId, LocalDateTime newTime);
    void cancel(String appointmentId);
    Appointment getAppointment(String appointmentId);
    List<Appointment> getDoctorDailySchedule(String doctorId, LocalDate date);
    List<Appointment> getDoctorWeeklySchedule(String doctorId, LocalDate weekStart);
    List<LocalDateTime> getAvailableSlots(String doctorId, LocalDate date);
}
