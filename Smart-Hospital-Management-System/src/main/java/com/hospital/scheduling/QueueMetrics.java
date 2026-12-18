package com.hospital.scheduling;

public record QueueMetrics(long waiting, long called, long inConsultation, double averageWaitMinutes) { }
