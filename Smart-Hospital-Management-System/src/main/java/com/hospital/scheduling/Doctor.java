package com.hospital.scheduling;
import com.hospital.core.BaseEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Doctor extends BaseEntity {
    private String fullName, specialty;
    private String departmentId;
    private BigDecimal consultationFee;
    private final int slotDurationMinutes;
    private boolean active;
    private DoctorSchedule schedule;

    public Doctor(String doctorId, String fullName, String departmentId,String specialty,
        BigDecimal consultationFee, int slotDurationMinutes,  boolean active,DoctorSchedule schedule) {
        super(doctorId);
        this.fullName = fullName;
        this.specialty = specialty;
        this.active = active;
        this.departmentId = departmentId;
        this.consultationFee = consultationFee;
        this.slotDurationMinutes = slotDurationMinutes;
        this.schedule = schedule;
    }

    public String getDoctorId() {
        return getId();
    }

    public String getFullName() {
        return fullName;
    }

    public String getSpecialty() {
        return specialty;
    }

    public boolean isActive() {
        return active;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
        touch();
    }

    public void setSpecialty(String specialty) {
        this.specialty = specialty;
        touch(); 
    }

    public void setActive(boolean active) {
        this.active = active;
        touch();
    }

    public String getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(String departmentId) {
        this.departmentId = departmentId;
        touch();
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(BigDecimal consultationFee) {
        this.consultationFee = consultationFee;
        touch();
    }

    public int getSlotDurationMinutes() {
        return slotDurationMinutes;
    }

    public DoctorSchedule getSchedule() {
        return schedule;
    }

    public void setSchedule(DoctorSchedule schedule) {
        this.schedule = schedule;
        touch();
    }

    public void deactivate() { active = false; touch(); }
    public void assignDepartment(String id) { setDepartmentId(id); }
    public void updateSchedule(DoctorSchedule s) { setSchedule(s); }
    void restoreActive(boolean value) { active = value; }

    public boolean isWithinWorkingHours(LocalDateTime dateTime,int minutes) {
        if (schedule == null) return false;
        return schedule.isWithinWorkingHours(dateTime,minutes);
    }


}
