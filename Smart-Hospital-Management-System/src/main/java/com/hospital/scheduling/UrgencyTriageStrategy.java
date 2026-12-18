package com.hospital.scheduling;

public class UrgencyTriageStrategy implements QueuePriorityStrategy {
    private final QueuePriorityStrategy tieBreak = new FifoQueueStrategy();
    @Override public int compare(QueueEntry a, QueueEntry b) {
        int byPriority = b.getPriority().compareTo(a.getPriority());
        return byPriority != 0 ? byPriority : tieBreak.compare(a, b);
    }
}
