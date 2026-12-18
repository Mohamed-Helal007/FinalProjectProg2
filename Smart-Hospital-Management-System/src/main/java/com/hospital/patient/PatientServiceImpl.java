package com.hospital.patient;

import com.hospital.core.IdGenerator;
import com.hospital.exception.DuplicateRecordException;
import com.hospital.exception.EntityNotFoundException;
import com.hospital.exception.InvalidInputException;
import com.hospital.persistence.Repository;
import com.hospital.validation.ValidationResult;
import com.hospital.validation.Validator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class PatientServiceImpl implements PatientService {

    private final Repository<Patient, String> patientRepository;
    private final Validator<Patient> patientValidator;
    private final PatientHistoryProvider historyProvider;

    public PatientServiceImpl(Repository<Patient, String> patientRepository,
                              Validator<Patient> patientValidator) {
        this(patientRepository, patientValidator, PatientHistoryProvider.EMPTY);
    }

    public PatientServiceImpl(Repository<Patient, String> patientRepository,
                              Validator<Patient> patientValidator,
                              PatientHistoryProvider historyProvider) {
        this.patientRepository = Objects.requireNonNull(patientRepository, "Patient repository must not be null.");
        this.patientValidator = Objects.requireNonNull(patientValidator, "Patient validator must not be null.");
        this.historyProvider = historyProvider == null ? PatientHistoryProvider.EMPTY : historyProvider;
    }

    @Override
    public Patient registerPatient(String fullName,
                                   String phone,
                                   String address,
                                   LocalDate dateOfBirth,
                                   String emergencyContact,
                                   List<String> allergies) {
        List<Patient> existingPatients = patientRepository.findAll();
        List<String> existingIds = new ArrayList<>(existingPatients.size());
        for (Patient existing : existingPatients) {
            existingIds.add(existing.getId());
        }
        String newId = IdGenerator.nextSequentialId("P-", 1001, 4, existingIds);

        Patient candidate = new Patient(newId, fullName, phone, address, dateOfBirth, emergencyContact, allergies);
        ValidationResult validation = patientValidator.validate(candidate);
        if (!validation.isValid()) {
            throw new InvalidInputException(validation);
        }

        ensureNoDuplicatePhone(candidate.getPhone(), null, existingPatients);
        patientRepository.save(candidate);
        return candidate;
    }

    @Override
    public Patient updatePatient(String patientId,
                                 String fullName,
                                 String phone,
                                 String address,
                                 LocalDate dateOfBirth,
                                 String emergencyContact,
                                 List<String> allergies,
                                 PatientStatus status) {
        Patient existing = getPatientById(patientId);
        Patient updated = new Patient(
                existing.getId(),
                fullName,
                phone,
                address,
                dateOfBirth,
                emergencyContact,
                allergies
        );
        PatientStatus effectiveStatus = status == null ? existing.getStatus() : status;
        if (effectiveStatus == PatientStatus.INACTIVE) {
            updated.deactivate();
        }
        if (existing.getLastVisitDate() != null) {
            updated.recordVisitDate(existing.getLastVisitDate());
        }
        updated.restoreAuditMetadata(existing.getCreatedAt(), existing.getUpdatedAt(), existing.getVersion() + 1);

        ValidationResult validation = patientValidator.validate(updated);
        if (!validation.isValid()) {
            throw new InvalidInputException(validation);
        }

        ensureNoDuplicatePhone(updated.getPhone(), existing.getId(), patientRepository.findAll());
        patientRepository.save(updated);
        return updated;
    }

    @Override
    public Patient getPatientById(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            throw new EntityNotFoundException("Patient", String.valueOf(patientId));
        }
        return patientRepository.findById(patientId.trim())
                .orElseThrow(() -> new EntityNotFoundException("Patient", patientId.trim()));
    }

    @Override
    public Optional<Patient> findById(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            return Optional.empty();
        }
        return patientRepository.findById(patientId.trim());
    }

    @Override
    public void deactivatePatient(String patientId) {
        Patient patient = getPatientById(patientId);
        patient.deactivate();
        patientRepository.save(patient);
    }

    @Override
    public void recordPatientVisit(String patientId, LocalDate visitDate) {
        Patient patient = getPatientById(patientId);
        patient.recordVisitDate(visitDate == null ? LocalDate.now() : visitDate);
        patientRepository.save(patient);
    }

    @Override
    public PatientProfileSummary getPatientHistorySummary(String patientId) {
        Patient patient = getPatientById(patientId);
        String id = patient.getId();
        return new PatientProfileSummary(
                patient,
                historyProvider.getMedicalHistorySummaries(id),
                historyProvider.getAppointmentSummaries(id),
                historyProvider.getInvoiceSummaries(id)
        );
    }

    private void ensureNoDuplicatePhone(String phone, String excludePatientId, List<Patient> existingPatients) {
        String normalizedPhone = phone.replaceAll("[^0-9]", "");
        for (Patient p : existingPatients) {
            if (excludePatientId != null && p.getId().equals(excludePatientId)) {
                continue;
            }
            String existingNormalized = p.getPhone().replaceAll("[^0-9]", "");
            if (existingNormalized.equals(normalizedPhone)) {
                throw new DuplicateRecordException(
                        "A patient is already registered with phone number: " + phone + " (ID: " + p.getId() + ")");
            }
        }
    }
}
