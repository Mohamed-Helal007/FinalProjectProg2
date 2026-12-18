package com.hospital.scheduling;

import java.util.Comparator;

public class FifoQueueStrategy implements QueuePriorityStrategy {
    private static final Comparator<QueueEntry> ORDER = Comparator
            .comparingInt(QueueEntry::getNoResponseCount)
            .thenComparing(QueueEntry::getCheckInTime);
    @Override public int compare(QueueEntry a, QueueEntry b) { return ORDER.compare(a, b); }
}
