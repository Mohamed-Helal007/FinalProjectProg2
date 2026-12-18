package com.hospital.persistence;

import com.hospital.scheduling.*;
import java.nio.file.Path;
import java.util.List;
import java.time.LocalDateTime;

public class CsvQueueRepository extends AbstractCsvRepository<QueueEntry, String> {
    public CsvQueueRepository(Path dataDir) {
        super(dataDir.resolve("queue_entries.csv"));
        loadAll();
    }
    @Override protected List<String> getHeaders() {
        return List.of("tokenId", "patientId", "doctorId", "appointmentId",
                "priority", "status", "checkInTime", "noResponseCount");
    }
    @Override protected List<String> toRow(QueueEntry x) {
        return List.of(x.getId(), x.getPatientId(), x.getDoctorId(), x.getAppointmentId(), x.getPriority().name(),
                x.getStatus().name(), x.getCheckInTime().toString(), String.valueOf(x.getNoResponseCount()));
    }
    @Override protected QueueEntry fromRow(List<String> r) {
        return new QueueEntry(r.get(0), r.get(1), r.get(2), r.get(3), QueuePriority.valueOf(r.get(4)),
                QueueStatus.valueOf(r.get(5)), LocalDateTime.parse(r.get(6)), Integer.parseInt(r.get(7)));
    }
}
