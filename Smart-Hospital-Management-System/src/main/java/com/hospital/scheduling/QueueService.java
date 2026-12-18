package com.hospital.scheduling;

import java.util.*;

public interface QueueService {
    QueueEntry checkIn(String patientId, String appointmentId, QueuePriority priority);
    Optional<QueueEntry> callNextPatient(String doctorId);
    void startConsultation(String tokenId);
    void completeConsultation(String tokenId);
    void markNoResponse(String tokenId);
    List<QueueEntry> getWaitingList(String doctorId);
    QueueMetrics getQueueMetrics();
    void setStrategy(QueuePriorityStrategy strategy);
}
