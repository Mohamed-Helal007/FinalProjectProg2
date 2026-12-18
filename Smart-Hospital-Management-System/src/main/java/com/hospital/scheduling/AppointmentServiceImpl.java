package com.hospital.scheduling;

import com.hospital.core.IdGenerator;
import com.hospital.exception.*;
import com.hospital.persistence.Repository;
import com.hospital.validation.*;
import java.time.*;
import java.util.*;
import java.util.function.Predicate;

public class AppointmentServiceImpl implements AppointmentService {
    private final Repository<Appointment, String> appointments;
    private final Repository<QueueEntry, String> queue;
    private final DoctorDepartmentService doctors;
    private final Predicate<String> isActivePatient;
    private final Validator<Appointment> validator;
    private final Clock clock;

    public AppointmentServiceImpl(Repository<Appointment, String> appointments,
                                  Repository<QueueEntry, String> queue, DoctorDepartmentService doctors,
                                  Predicate<String> isActivePatient, Clock clock) {
        this.appointments = appointments;
        this.queue = queue;
        this.doctors = doctors;
        this.isActivePatient = isActivePatient;
        this.validator = new AppointmentValidator(clock);
        this.clock = clock;
    }

    @Override public Appointment bookAppointment(String patientId, String doctorId, LocalDateTime dateTime) {
        if (!isActivePatient.test(patientId)) {
            throw new EntityNotFoundException("No active patient: " , patientId);
        }
        Doctor doctor = activeDoctor(doctorId);
        String prefix = "APT-" + dateTime.getYear() + "-";
        List<String> sameYearIds = appointments.findAll().stream()
                .filter(a -> a.getId().startsWith(prefix))
                .map(Appointment::getId)
                .toList();
        String id = IdGenerator.nextSequentialId(prefix, 1, 4, sameYearIds);
        Appointment a = new Appointment(id, patientId, doctorId,
                doctor.getDepartmentId(), dateTime, doctor.getSlotDurationMinutes(), AppointmentStatus.BOOKED);
        ValidationResult result = validator.validate(a);
        if (!result.isValid()) throw new IllegalArgumentException(result.getErrors().toString());
        checkSlot(doctor, patientId, dateTime, a.getDurationMinutes(), null);
        appointments.save(a);
        return a;
    }

    @Override public void reschedule(String appointmentId, LocalDateTime newTime) {
        Appointment a = getAppointment(appointmentId);
        if (a.getStatus() != AppointmentStatus.BOOKED) {
            throw new InvalidStateTransitionException("Only BOOKED appointments can be rescheduled");
        }
        if (newTime.isBefore(LocalDateTime.now(clock))) throw new IllegalArgumentException("Time must be in the future");
        checkSlot(activeDoctor(a.getDoctorId()), a.getPatientId(), newTime, a.getDurationMinutes(), a.getId());
        LocalDateTime old = a.getDateTime();
        a.setDateTime(newTime);
        try { appointments.save(a); } catch (StorageException ex) { a.setDateTime(old); throw ex; }
    }

    @Override public void cancel(String appointmentId) {
        Appointment a = getAppointment(appointmentId);
        AppointmentStatus old = a.getStatus();
        a.cancel();
        try {
            appointments.save(a);
            for (QueueEntry e : queue.findAll()) {
                if (e.getAppointmentId().equals(appointmentId)) queue.deleteById(e.getId());
            }
        } catch (StorageException ex) {
            a.restore(old);
            appointments.save(a);
            throw ex;
        }
    }

    @Override public Appointment getAppointment(String id) {
        return appointments.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Appointment not found: " , id));
    }

    @Override public List<Appointment> getDoctorDailySchedule(String doctorId, LocalDate date) {
        return between(doctorId, date, date.plusDays(1));
    }

    @Override public List<Appointment> getDoctorWeeklySchedule(String doctorId, LocalDate weekStart) {
        return between(doctorId, weekStart, weekStart.plusDays(7));
    }

    @Override public List<LocalDateTime> getAvailableSlots(String doctorId, LocalDate date) {
        Doctor doctor = activeDoctor(doctorId);
        List<LocalDateTime> free = new ArrayList<>();
        Optional<TimeRange> hours = doctor.getSchedule().hoursOn(date.getDayOfWeek());
        if (hours.isEmpty()) return free;
        int minutes = doctor.getSlotDurationMinutes();
        List<Appointment> taken = getDoctorDailySchedule(doctorId, date).stream()
                .filter(Appointment::occupiesSlot).toList();
        LocalDateTime end = date.atTime(hours.get().end());
        for (LocalDateTime slot = date.atTime(hours.get().start());
             !slot.plusMinutes(minutes).isAfter(end); slot = slot.plusMinutes(minutes)) {
            LocalDateTime s = slot;
            if (!s.isBefore(LocalDateTime.now(clock)) && taken.stream().noneMatch(a -> a.overlaps(s, minutes))) {
                free.add(s);
            }
        }
        return free;
    }

    private List<Appointment> between(String doctorId, LocalDate from, LocalDate toExclusive) {
        return appointments.findAll().stream()
                .filter(a -> a.getDoctorId().equals(doctorId))
                .filter(a -> !a.getDateTime().toLocalDate().isBefore(from)
                        && a.getDateTime().toLocalDate().isBefore(toExclusive))
                .sorted(Comparator.comparing(Appointment::getDateTime))
                .toList();
    }

    private Doctor activeDoctor(String id) {
        Doctor d = doctors.getDoctor(id);
        if (!d.isActive()) throw new InactiveDoctorException("Doctor is inactive: " + id);
        return d;
    }

    private void checkSlot(Doctor doctor, String patientId, LocalDateTime start, int minutes, String ignoreId) {
        if (!doctor.isWithinWorkingHours(start, minutes)) {
            throw new ScheduleConflictException("Outside working hours of " + doctor.getId());
        }
        boolean clash = appointments.findAll().stream()
                .filter(a -> !a.getId().equals(ignoreId) && a.occupiesSlot())
                .filter(a -> a.getDoctorId().equals(doctor.getId()) || a.getPatientId().equals(patientId))
                .anyMatch(a -> a.overlaps(start, minutes));
        if (clash) throw new ScheduleConflictException("Doctor or patient is already booked at " + start);
    }
}