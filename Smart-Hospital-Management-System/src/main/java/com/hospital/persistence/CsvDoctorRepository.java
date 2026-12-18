package com.hospital.persistence;

import com.hospital.scheduling.*;
import java.nio.file.Path;
import java.util.List;
import java.math.BigDecimal;

public class CsvDoctorRepository extends AbstractCsvRepository<Doctor, String> {
    public CsvDoctorRepository(Path dataDir) {
        super(dataDir.resolve("doctors.csv"));
        loadAll();
    }
    @Override protected List<String> getHeaders() {
        return List.of("doctorId", "fullName", "departmentId", "specialty",
                "consultationFee", "slotDurationMin", "active", "weeklyHoursSpec");
    }
    @Override protected List<String> toRow(Doctor x) {
        return List.of(x.getId(), x.getFullName(), x.getDepartmentId(), x.getSpecialty(), x.getConsultationFee().toPlainString(),
                String.valueOf(x.getSlotDurationMinutes()), String.valueOf(x.isActive()), x.getSchedule().toSpec());
    }
    @Override protected Doctor fromRow(List<String> r) {
        return new Doctor(r.get(0), r.get(1), r.get(2), r.get(3), new BigDecimal(r.get(4)),
                Integer.parseInt(r.get(5)), Boolean.parseBoolean(r.get(6)), DoctorSchedule.fromSpec(r.get(7)));
    }
}
