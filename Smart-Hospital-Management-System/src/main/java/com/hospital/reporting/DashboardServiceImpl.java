package com.hospital.reporting;

import com.hospital.billing.Invoice;
import com.hospital.clinical.Consultation;
import com.hospital.clinical.Medication;
import com.hospital.clinical.StockStatus;
import com.hospital.persistence.Repository;
import com.hospital.patient.Patient;
import com.hospital.scheduling.Appointment;
import com.hospital.scheduling.AppointmentStatus;
import com.hospital.scheduling.Doctor;
import com.hospital.scheduling.QueueEntry;
import com.hospital.scheduling.QueueStatus;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DashboardServiceImpl implements DashboardService {
    private final Repository<Patient, String> patientRepository;
    private final Repository<Appointment, String> appointmentRepository;
    private final Repository<QueueEntry, String> queueRepository;
    private final Repository<Consultation, String> consultationRepository;
    private final Repository<Invoice, String> invoiceRepository;
    private final Repository<Medication, String> medicationRepository;
    private final Repository<Doctor, String> doctorRepository;
    private final Repository<ActivityLogEntry, String> logRepository;

    public DashboardServiceImpl(Repository<Patient, String> patientRepository,
                                Repository<Appointment, String> appointmentRepository,
                                Repository<QueueEntry, String> queueRepository,
                                Repository<Consultation, String> consultationRepository,
                                Repository<Invoice, String> invoiceRepository,
                                Repository<Medication, String> medicationRepository,
                                Repository<Doctor, String> doctorRepository,
                                Repository<ActivityLogEntry, String> logRepository) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.queueRepository = queueRepository;
        this.consultationRepository = consultationRepository;
        this.invoiceRepository = invoiceRepository;
        this.medicationRepository = medicationRepository;
        this.doctorRepository = doctorRepository;
        this.logRepository = logRepository;
    }

    @Override
    public DashboardMetrics getDashboardSnapshot() {
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        int patientsToday = 0;
        for (Patient patient : patientRepository.findAll()) {
            if (patient.getLastVisitDate() != null && patient.getLastVisitDate().equals(today)) {
                patientsToday++;
            }
        }

        int appointmentsToday = 0;
        int cancellationsToday = 0;
        for (Appointment appointment : appointmentRepository.findAll()) {
            if (appointment.getDateTime() == null || !appointment.getDateTime().toLocalDate().equals(today)) {
                continue;
            }
            appointmentsToday++;
            if (appointment.getState().getStatus() == AppointmentStatus.CANCELLED) {
                cancellationsToday++;
            }
        }

        int waiting = 0;
        int called = 0;
        int inConsultation = 0;
        double totalWaitMinutes = 0;
        int waitSamples = 0;
        for (QueueEntry entry : queueRepository.findAll()) {
            if (entry.getStatus() == QueueStatus.WAITING) {
                waiting++;
            } else if (entry.getStatus() == QueueStatus.CALLED) {
                called++;
            } else if (entry.getStatus() == QueueStatus.IN_CONSULTATION) {
                inConsultation++;
            }
            if (entry.getCheckInTime() != null && entry.getStatus() != QueueStatus.COMPLETED) {
                totalWaitMinutes += Duration.between(entry.getCheckInTime(), now).toMinutes();
                waitSamples++;
            }
        }

        int completedConsultations = 0;
        for (Consultation consultation : consultationRepository.findAll()) {
            if (consultation.getCompletedAt() != null && consultation.getCompletedAt().toLocalDate().equals(today)) {
                completedConsultations++;
            }
        }

        BigDecimal revenueToday = BigDecimal.ZERO;
        BigDecimal revenueWeek = BigDecimal.ZERO;
        for (Invoice invoice : invoiceRepository.findAll()) {
            if (invoice.getIssuedAt() == null || invoice.getTotalAmount() == null) {
                continue;
            }
            LocalDate issued = invoice.getIssuedAt().toLocalDate();
            if (issued.equals(today)) {
                revenueToday = revenueToday.add(invoice.getTotalAmount());
            }
            if (!issued.isBefore(today.minusDays(6)) && !issued.isAfter(today)) {
                revenueWeek = revenueWeek.add(invoice.getTotalAmount());
            }
        }

        List<String> lowStock = new ArrayList<>();
        for (Medication medication : medicationRepository.findAll()) {
            StockStatus status = medication.getStockStatus();
            if (status == StockStatus.LOW_STOCK || status == StockStatus.OUT_OF_STOCK) {
                lowStock.add(medication.getName() + " (" + status + ")");
            }
        }

        List<String> schedules = new ArrayList<>();
        for (Doctor doctor : doctorRepository.findAll()) {
            schedules.add(doctor.getFullName() + " - " + doctor.getSpecialty());
        }

        List<ActivityLogEntry> recent = new ArrayList<>(logRepository.findAll());
        recent.sort(Comparator.comparing(ActivityLogEntry::getOccurredAt).reversed());
        if (recent.size() > 10) {
            recent = new ArrayList<>(recent.subList(0, 10));
        }

        double averageWait = waitSamples == 0 ? 0 : totalWaitMinutes / waitSamples;
        return new DashboardMetrics(patientsToday, appointmentsToday, cancellationsToday, waiting, called, inConsultation, completedConsultations, averageWait, revenueToday, revenueWeek, lowStock, schedules, recent);
    }
}
