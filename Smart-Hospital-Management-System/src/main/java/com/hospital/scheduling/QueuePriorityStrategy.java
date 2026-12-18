package com.hospital.scheduling;

/** Strategy pattern: a negative result means a is served first. */
public interface QueuePriorityStrategy {
    int compare(QueueEntry a, QueueEntry b);
}
