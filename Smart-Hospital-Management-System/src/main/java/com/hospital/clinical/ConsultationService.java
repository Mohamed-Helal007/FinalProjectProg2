package com.hospital.clinical;

import java.util.List;

public interface ConsultationService {

    List<MedicalRecord> getPatientMedicalHistory(
            String patientId
    );

    Consultation completeConsultation(
            Consultation.Builder builder
    );
}