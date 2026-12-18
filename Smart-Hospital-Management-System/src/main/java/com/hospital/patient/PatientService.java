package com.hospital.patient;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PatientService {

    Patient registerPatient(String fullName,
                            String phone,
                            String address,
                            LocalDate dateOfBirth,
                            String emergencyContact,
                            List<String> allergies);

    Patient updatePatient(String patientId,
                          String fullName,
                          String phone,
                          String address,
                          LocalDate dateOfBirth,
                          String emergencyContact,
                          List<String> allergies,
                          PatientStatus status);

    Patient getPatientById(String patientId);

    Optional<Patient> findById(String patientId);

    void deactivatePatient(String patientId);

    void recordPatientVisit(String patientId, LocalDate visitDate);

    PatientProfileSummary getPatientHistorySummary(String patientId);
}
