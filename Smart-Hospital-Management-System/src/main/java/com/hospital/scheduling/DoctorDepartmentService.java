package com.hospital.scheduling;

import java.math.BigDecimal;
import java.util.List;

public interface DoctorDepartmentService {
    Department addDepartment(String name, String description);
    Doctor addDoctor(String fullName, String departmentId, String specialty, BigDecimal fee,
                     int slotMinutes, DoctorSchedule schedule);
    void updateSchedule(String doctorId, DoctorSchedule schedule);
    void assignDepartment(String doctorId, String departmentId);
    void deactivateDoctor(String doctorId);
    Doctor getDoctor(String doctorId);
    List<Doctor> getDoctorsByDepartment(String departmentId);
}
