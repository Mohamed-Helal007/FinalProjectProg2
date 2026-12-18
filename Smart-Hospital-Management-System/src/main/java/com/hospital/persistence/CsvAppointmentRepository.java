package com.hospital.persistence;

import com.hospital.scheduling.*;
import java.nio.file.Path;
import java.util.List;
import java.time.LocalDateTime;

public class CsvAppointmentRepository extends AbstractCsvRepository<Appointment, String> {
    public CsvAppointmentRepository(Path dataDir) {
        super(dataDir.resolve("appointments.csv"));
        loadAll();
    }
    @Override protected List<String> getHeaders() {
        return List.of("appointmentId", "patientId", "doctorId", "departmentId",
                "dateTime", "durationMin", "status");
    }
    @Override protected List<String> toRow(Appointment x) {
        return List.of(x.getId(), x.getPatientId(), x.getDoctorId(), x.getDepartmentId(), x.getDateTime().toString(),
                String.valueOf(x.getDurationMinutes()), x.getStatus().name());
    }
    @Override protected Appointment fromRow(List<String> r) {
        return new Appointment(r.get(0), r.get(1), r.get(2), r.get(3), LocalDateTime.parse(r.get(4)),
                Integer.parseInt(r.get(5)), AppointmentStatus.valueOf(r.get(6)));
    }
}
