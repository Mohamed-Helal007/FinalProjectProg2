package com.hospital.persistence;

import com.hospital.clinical.Consultation;
import com.hospital.clinical.VitalSigns;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

public class CsvConsultationRepository
        extends AbstractCsvRepository<Consultation, String> {

    public CsvConsultationRepository(Path filePath) {
        super(filePath);
    }

    @Override
    protected List<String> getHeaders() {
        return Arrays.asList(
                "consultationId",
                "appointmentId",
                "patientId",
                "doctorId",
                "bp",
                "hr",
                "temp",
                "spo2",
                "symptoms",
                "diagnosis",
                "notes",
                "completedAt"
        );
    }

    @Override
    protected List<String> toRow(Consultation c) {

        VitalSigns vitals = c.getVitals();

        return Arrays.asList(
                c.getConsultationId(),
                emptyIfNull(c.getAppointmentId()),
                c.getPatientId(),
                c.getDoctorId(),

                vitals == null ? ""
                        : emptyIfNull(vitals.getBloodPressure()),

                vitals == null ? ""
                        : String.valueOf(vitals.getHeartRateBpm()),

                vitals == null ? ""
                        : String.valueOf(vitals.getTemperatureCelsius()),

                vitals == null ? ""
                        : String.valueOf(vitals.getOxygenSaturation()),

                emptyIfNull(c.getSymptoms()),
                c.getDiagnosis(),
                emptyIfNull(c.getClinicalNotes()),

                c.getCompletedAt() == null ? ""
                        : c.getCompletedAt().toString()
        );
    }

    @Override
    protected Consultation fromRow(List<String> fields) {

        if (fields.size() != 12) {
            throw new IllegalArgumentException(
                    "Consultation row must have 12 columns");
        }

        Consultation.Builder builder = new Consultation.Builder()
                .consultationId(fields.get(0))
                .appointmentId(fields.get(1))
                .patientId(fields.get(2))
                .doctorId(fields.get(3))
                .symptoms(fields.get(8))
                .diagnosis(fields.get(9))
                .clinicalNotes(fields.get(10));

        boolean hasVitals = false;

        for (int i = 4; i <= 7; i++) {
            if (!fields.get(i).isEmpty()) {
                hasVitals = true;
            }
        }

        if (hasVitals) {

            for (int i = 4; i <= 7; i++) {
                if (fields.get(i).isEmpty()) {
                    throw new IllegalArgumentException(
                            "Incomplete vital signs");
                }
            }

            VitalSigns vitals = new VitalSigns(
                    fields.get(4),
                    Integer.parseInt(fields.get(5)),
                    Double.parseDouble(fields.get(6)),
                    Integer.parseInt(fields.get(7))
            );

            builder.vitals(vitals);
        }

        if (!fields.get(11).isEmpty()) {
            builder.completedAt(
                    LocalDateTime.parse(fields.get(11))
            );
        }

        return builder.build();
    }

    private String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}