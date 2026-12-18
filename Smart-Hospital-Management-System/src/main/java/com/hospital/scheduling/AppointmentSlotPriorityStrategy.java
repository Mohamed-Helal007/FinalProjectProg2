package com.hospital.scheduling;

import java.time.LocalDateTime;
import java.util.function.Function;

public class AppointmentSlotPriorityStrategy implements QueuePriorityStrategy {
    private final Function<String, LocalDateTime> slotTimeOf;
    private final QueuePriorityStrategy tieBreak = new FifoQueueStrategy();

    public AppointmentSlotPriorityStrategy(Function<String, LocalDateTime> slotTimeOf) {
        this.slotTimeOf = slotTimeOf;
    }
    @Override public int compare(QueueEntry a, QueueEntry b) {
        int bySlot = slotTimeOf.apply(a.getAppointmentId()).compareTo(slotTimeOf.apply(b.getAppointmentId()));
        return bySlot != 0 ? bySlot : tieBreak.compare(a, b);
    }
}
