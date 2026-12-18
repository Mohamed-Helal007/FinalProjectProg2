package com.hospital.reporting;

import java.math.BigDecimal;
import java.util.*;

public final class DashboardMetrics {
    private final int patientsToday;
    private final int appointmentsToday;
    private final int cancellationsToday;
    private final int waitingCount;
    private final int calledCount;
    private final int inConsultationCount;
    private final int completedConsultationsToday;
    private final double averageWaitMinutes;
    private final BigDecimal revenueToday;
    private final BigDecimal revenueWeek;
    private final List<String> lowStockMedications;
    private final List<String> doctorSchedules;
    private final List<ActivityLogEntry> recentActivity;

    public DashboardMetrics(int patientsToday, int appointmentsToday, int cancellationsToday,
                            int waitingCount, int calledCount, int inConsultationCount,
                            int completedConsultationsToday, double averageWaitMinutes,
                            BigDecimal revenueToday, BigDecimal revenueWeek,
                            List<String> lowStockMedications, List<String> doctorSchedules,
                            List<ActivityLogEntry> recentActivity) {
        this.patientsToday = patientsToday;
        this.appointmentsToday = appointmentsToday;
        this.cancellationsToday = cancellationsToday;
        this.waitingCount = waitingCount;
        this.calledCount = calledCount;
        this.inConsultationCount = inConsultationCount;
        this.completedConsultationsToday = completedConsultationsToday;
        this.averageWaitMinutes = averageWaitMinutes;
        this.revenueToday = revenueToday;
        this.revenueWeek = revenueWeek;
        this.lowStockMedications = Collections.unmodifiableList(new ArrayList<>(lowStockMedications));
        this.doctorSchedules = Collections.unmodifiableList(new ArrayList<>(doctorSchedules));
        this.recentActivity = Collections.unmodifiableList(new ArrayList<>(recentActivity));
    }

    public int getPatientsToday() {
        return patientsToday;
    }

    public int getAppointmentsToday() {
        return appointmentsToday;
    }

    public int getCancellationsToday() {
        return cancellationsToday;
    }

    public int getWaitingCount() {
        return waitingCount;
    }

    public int getCalledCount() {
        return calledCount;
    }

    public int getInConsultationCount() {
        return inConsultationCount;
    }

    public int getCompletedConsultationsToday() {
        return completedConsultationsToday;
    }

    public double getAverageWaitMinutes() {
        return averageWaitMinutes;
    }

    public BigDecimal getRevenueToday() {
        return revenueToday;
    }

    public BigDecimal getRevenueWeek() {
        return revenueWeek;
    }

    public List<String> getLowStockMedications() {
        return lowStockMedications;
    }

    public List<String> getDoctorSchedules() {
        return doctorSchedules;
    }

    public List<ActivityLogEntry> getRecentActivity() {
        return recentActivity;
    }
}
