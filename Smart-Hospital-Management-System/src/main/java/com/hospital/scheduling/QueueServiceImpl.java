package com.hospital.scheduling;

import com.hospital.clinical.event.HospitalEventBus;
import com.hospital.core.IdGenerator;
import com.hospital.exception.*;
import com.hospital.persistence.Repository;
import java.time.*;
import java.util.*;
import java.util.function.Consumer;

public class QueueServiceImpl implements QueueService {
    private final Repository<QueueEntry, String> queue;
    private final Repository<Appointment, String> appointments;
    private final HospitalEventBus bus;
    private final Clock clock;
    private QueuePriorityStrategy strategy;

    public QueueServiceImpl(Repository<QueueEntry, String> queue, Repository<Appointment, String> appointments,
                            QueuePriorityStrategy strategy, HospitalEventBus bus, Clock clock) {
        this.queue = queue;
        this.appointments = appointments;
        this.strategy = strategy;
        this.bus = bus;
        this.clock = clock;
    }

    @Override public void setStrategy(QueuePriorityStrategy s) { strategy = Objects.requireNonNull(s); }

    @Override public QueueEntry checkIn(String patientId, String appointmentId, QueuePriority priority) {
        Objects.requireNonNull(priority);
        Appointment a = appointment(appointmentId);
        if (!a.getPatientId().equals(patientId)) {
            throw new IllegalArgumentException("Appointment does not belong to patient " + patientId);
        }
        if (!a.getDateTime().toLocalDate().equals(LocalDate.now(clock))) {
            throw new ScheduleConflictException("Check-in is only allowed on the appointment day");
        }
        AppointmentStatus old = a.getStatus();
        a.checkIn();
        String id = IdGenerator.nextSequentialId("Q-", 1, 3,
                queue.findAll().stream().map(QueueEntry::getId).toList());
        QueueEntry e = new QueueEntry(id, patientId, a.getDoctorId(),
                appointmentId, priority, QueueStatus.WAITING, LocalDateTime.now(clock), 0);
        try {
            queue.save(e);
            appointments.save(a);
        } catch (StorageException ex) {
            a.restore(old);
            queue.deleteById(e.getId());
            throw ex;
        }
        publish("CHECK_IN", patientId + " checked in with token " + e.getId());
        return e;
    }

    @Override public List<QueueEntry> getWaitingList(String doctorId) {
        return today().stream()
                .filter(e -> e.getDoctorId().equals(doctorId) && e.getStatus() == QueueStatus.WAITING)
                .sorted(strategy::compare)
                .toList();
    }

    @Override public Optional<QueueEntry> callNextPatient(String doctorId) {
        boolean busy = today().stream().anyMatch(e -> e.getDoctorId().equals(doctorId)
                && (e.getStatus() == QueueStatus.CALLED || e.getStatus() == QueueStatus.IN_CONSULTATION));
        if (busy) throw new InvalidStateTransitionException("Doctor " + doctorId + " already has an active patient");
        Optional<QueueEntry> next = getWaitingList(doctorId).stream().findFirst();
        next.ifPresent(e -> {
            e.moveTo(QueueStatus.WAITING, QueueStatus.CALLED);
            try { queue.save(e); }
            catch (StorageException ex) { e.restore(QueueStatus.WAITING, e.getNoResponseCount()); throw ex; }
            publish("PATIENT_CALLED", "Token " + e.getId() + " called by " + doctorId);
        });
        return next;
    }

    @Override public void startConsultation(String tokenId) {
        QueueEntry e = entry(tokenId);
        changeBoth(e, QueueStatus.CALLED, QueueStatus.IN_CONSULTATION, Appointment::startConsultation);
    }

    @Override public void completeConsultation(String tokenId) {
        QueueEntry e = entry(tokenId);
        changeBoth(e, QueueStatus.IN_CONSULTATION, QueueStatus.COMPLETED, Appointment::complete);
    }

    /** First miss: back to the queue. Second miss: NO_RESPONSE and the appointment becomes NO_SHOW. */
    @Override public void markNoResponse(String tokenId) {
        QueueEntry e = entry(tokenId);
        boolean finalMiss = e.getNoResponseCount() >= 1;
        changeBoth(e, QueueStatus.CALLED, finalMiss ? QueueStatus.NO_RESPONSE : QueueStatus.WAITING,
                finalMiss ? Appointment::markNoShow : a -> { });
        publish("NO_RESPONSE", "Token " + tokenId + (finalMiss ? " marked no-show" : " requeued"));
    }

    /** Average wait covers patients still waiting today. */
    @Override public QueueMetrics getQueueMetrics() {
        List<QueueEntry> all = today();
        LocalDateTime now = LocalDateTime.now(clock);
        double avg = all.stream().filter(e -> e.getStatus() == QueueStatus.WAITING)
                .mapToLong(e -> Duration.between(e.getCheckInTime(), now).toMinutes())
                .average().orElse(0);
        return new QueueMetrics(count(all, QueueStatus.WAITING), count(all, QueueStatus.CALLED),
                count(all, QueueStatus.IN_CONSULTATION), avg);
    }

    /** Changes the token and its appointment together, undoing both if either step fails. */
    private void changeBoth(QueueEntry e, QueueStatus from, QueueStatus to, Consumer<Appointment> change) {
        Appointment a = appointment(e.getAppointmentId());
        QueueStatus oldStatus = e.getStatus();
        int oldCount = e.getNoResponseCount();
        AppointmentStatus oldAppointment = a.getStatus();
        boolean missed = from == QueueStatus.CALLED
                && (to == QueueStatus.WAITING || to == QueueStatus.NO_RESPONSE);
        boolean queueSaved = false;
        try {
            if (missed) e.recordNoResponse(to);
            else e.moveTo(from, to);
            change.accept(a);
            queue.save(e);
            queueSaved = true;
            appointments.save(a);
        } catch (HospitalException ex) {
            e.restore(oldStatus, oldCount);
            a.restore(oldAppointment);
            if (queueSaved) queue.save(e);
            throw ex;
        }
    }

    private static long count(List<QueueEntry> list, QueueStatus s) {
        return list.stream().filter(e -> e.getStatus() == s).count();
    }

    private List<QueueEntry> today() {
        LocalDate date = LocalDate.now(clock);
        return queue.findAll().stream().filter(e -> e.getCheckInTime().toLocalDate().equals(date)).toList();
    }

    private QueueEntry entry(String id) {
        return queue.findById(id).orElseThrow(() -> new EntityNotFoundException("Token not found: " , id));
    }

    private Appointment appointment(String id) {
        return appointments.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Appointment not found: " , id));
    }

    private void publish(String type, String summary) {
        bus.publish(new SchedulingEvent(type, LocalDateTime.now(clock), summary));
    }
}