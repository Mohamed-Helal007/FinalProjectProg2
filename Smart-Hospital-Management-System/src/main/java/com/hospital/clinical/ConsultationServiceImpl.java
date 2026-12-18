package com.hospital.clinical;

import com.hospital.core.IdGenerator;
import com.hospital.core.TransactionCoordinator;
import com.hospital.core.TransactionalRepository;
import com.hospital.persistence.Repository;
import com.hospital.scheduling.*;
import com.hospital.validation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ConsultationServiceImpl implements ConsultationService {

    private final Repository<Consultation, String> consultationRepo;
    private final Repository<MedicalRecord, String> medicalRecordRepo;
    private final Repository<Appointment, String> appointmentRepo;
    private final Repository<QueueEntry, String> queueRepo;

    private final AppointmentService appointmentService;
    private final QueueService queueService;
    private final Validator<Consultation> validator;
    private final TransactionCoordinator transaction;

    public ConsultationServiceImpl(
            Repository<Consultation, String> consultationRepo,
            Repository<MedicalRecord, String> medicalRecordRepo,
            Repository<Appointment, String> appointmentRepo,
            Repository<QueueEntry, String> queueRepo,
            AppointmentService appointmentService,
            QueueService queueService,
            Validator<Consultation> validator,
            TransactionCoordinator transaction) {

        this.consultationRepo = consultationRepo;
        this.medicalRecordRepo = medicalRecordRepo;
        this.appointmentRepo = appointmentRepo;
        this.queueRepo = queueRepo;
        this.appointmentService = appointmentService;
        this.queueService = queueService;
        this.validator = validator;
        this.transaction = transaction;

        if (!(consultationRepo instanceof TransactionalRepository)
                || !(medicalRecordRepo instanceof TransactionalRepository)
                || !(appointmentRepo instanceof TransactionalRepository)
                || !(queueRepo instanceof TransactionalRepository)) {
            throw new IllegalArgumentException(
                    "All repositories must support transactions");
        }
    }

    @Override
    public List<MedicalRecord> getPatientMedicalHistory(String patientId) {

        if (patientId == null || patientId.isBlank()) {
            throw new IllegalArgumentException("Patient ID is required");
        }

        List<MedicalRecord> history = new ArrayList<>();

        for (MedicalRecord record : medicalRecordRepo.findAll()) {
            if (record.getPatientId().equals(patientId)) {
                history.add(record);
            }
        }

        return history;
    }

    @Override
    public Consultation completeConsultation(Consultation.Builder builder) {

        if (builder == null) {
            throw new IllegalArgumentException("Builder is required");
        }

        if (validator == null || transaction == null
                || appointmentService == null || queueService == null) {
            throw new IllegalStateException(
                    "Consultation service dependencies are missing");
        }

        Consultation consultation = builder.build();

        ValidationResult result = validator.validate(consultation);

        if (result == null || !result.isValid()) {
            throw new IllegalArgumentException(
                    result == null ? "Validation failed"
                            : result.getSummaryMessage());
        }

        String appointmentId = consultation.getAppointmentId();

        Appointment appointment = appointmentService.getAppointment(appointmentId);

        if (!appointment.getPatientId().equals(consultation.getPatientId())
                || !appointment.getDoctorId().equals(consultation.getDoctorId())) {
            throw new IllegalArgumentException(
                    "Consultation does not match appointment");
        }

        if (appointment.getStatus() != AppointmentStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "Appointment must be IN_PROGRESS");
        }

        QueueEntry activeEntry = null;

        for (QueueEntry entry : queueRepo.findAll()) {
            if (entry.getAppointmentId().equals(appointmentId)
                    && entry.getStatus() == QueueStatus.IN_CONSULTATION) {

                if (activeEntry != null) {
                    throw new IllegalStateException(
                            "Multiple active queue entries");
                }

                activeEntry = entry;
            }
        }

        if (activeEntry == null) {
            throw new IllegalStateException("Active queue entry not found");
        }

        String tokenId = activeEntry.getTokenId();

        List<TransactionalRepository> repositories = List.of(
                (TransactionalRepository) consultationRepo,
                (TransactionalRepository) medicalRecordRepo,
                (TransactionalRepository) appointmentRepo,
                (TransactionalRepository) queueRepo
        );

        return transaction.executeInTransaction(repositories, () -> {

            if (consultationRepo.existsById(consultation.getConsultationId())) {
                throw new IllegalStateException("Consultation already exists");
            }

            Appointment current = appointmentService.getAppointment(appointmentId);

            if (current.getStatus() != AppointmentStatus.IN_PROGRESS) {
                throw new IllegalStateException("Appointment status changed");
            }

            QueueEntry queueEntry = queueRepo.findById(tokenId)
                    .orElseThrow(() -> new IllegalStateException(
                            "Queue entry not found"));

            if (queueEntry.getStatus() != QueueStatus.IN_CONSULTATION
                    || !queueEntry.getAppointmentId().equals(appointmentId)) {
                throw new IllegalStateException("Queue status changed");
            }

            List<String> existingIds = new ArrayList<>();

            for (MedicalRecord record : medicalRecordRepo.findAll()) {
                existingIds.add(record.getRecordId());
            }

            String recordId = IdGenerator.nextSequentialId(
                    "MR-", 1, 4, existingIds);

            MedicalRecord medicalRecord = new MedicalRecord(
                    recordId,
                    consultation.getPatientId(),
                    consultation.getConsultationId(),
                    consultation.getDiagnosis(),
                    LocalDateTime.now()
            );

            consultationRepo.save(consultation);
            medicalRecordRepo.save(medicalRecord);

            queueService.completeConsultation(tokenId);

            return consultation;
        });
    }
}