package com.hospital.persistence;

import com.hospital.patient.Patient;
import com.hospital.patient.PatientStatus;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class CsvPatientRepository extends AbstractCsvRepository<Patient, String> {

    private static final List<String> HEADERS = List.of(
            "patientId", "fullName", "phone", "address", "dob",
            "emergencyContact", "allergies", "status", "lastVisitDate"
    );

    public CsvPatientRepository(Path filePath) {
        super(filePath);
    }

    @Override
    protected List<String> getHeaders() {
        return HEADERS;
    }

    @Override
    protected List<String> toRow(Patient patient) {
        return List.of(
                patient.getId(),
                patient.getFullName(),
                patient.getPhone(),
                patient.getAddress(),
                patient.getDateOfBirth().toString(),
                patient.getEmergencyContact(),
                codec.encodeList(patient.getAllergies()),
                patient.getStatus().name(),
                patient.getLastVisitDate() == null ? "" : patient.getLastVisitDate().toString()
        );
    }

    @Override
    protected Patient fromRow(List<String> fields) {
        String id = fields.get(0).trim();
        String fullName = fields.get(1).trim();
        String phone = fields.get(2).trim();
        String address = fields.get(3).trim();
        LocalDate dob = LocalDate.parse(fields.get(4).trim());
        String emergencyContact = fields.get(5).trim();
        List<String> allergies = codec.decodeList(fields.get(6));
        PatientStatus status = fields.get(7).isBlank()
                ? PatientStatus.ACTIVE
                : PatientStatus.valueOf(fields.get(7).trim());
        LocalDate lastVisit = fields.get(8).isBlank()
                ? null
                : LocalDate.parse(fields.get(8).trim());

        Patient patient = new Patient(id, fullName, phone, address, dob, emergencyContact, allergies);
        if (status == PatientStatus.INACTIVE) {
            patient.deactivate();
        }
        if (lastVisit != null) {
            patient.recordVisitDate(lastVisit);
        }
        return patient;
    }

    @Override
    protected Patient copyEntity(Patient entity) {
        Patient copy = new Patient(
                entity.getId(),
                entity.getFullName(),
                entity.getPhone(),
                entity.getAddress(),
                entity.getDateOfBirth(),
                entity.getEmergencyContact(),
                entity.getAllergies()
        );
        if (entity.getStatus() == PatientStatus.INACTIVE) {
            copy.deactivate();
        }
        if (entity.getLastVisitDate() != null) {
            copy.recordVisitDate(entity.getLastVisitDate());
        }
        copy.restoreAuditMetadata(entity.getCreatedAt(), entity.getUpdatedAt(), entity.getVersion());
        return copy;
    }

    public Optional<Patient> findByPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return Optional.empty();
        }
        String normalizedTarget = normalizePhone(phone);
        for (Patient patient : cache.values()) {
            if (normalizePhone(patient.getPhone()).equals(normalizedTarget)) {
                return Optional.of(copyEntity(patient));
            }
        }
        return Optional.empty();
    }

    private String normalizePhone(String phone) {
        return phone.replaceAll("[^0-9]", "");
    }
}
