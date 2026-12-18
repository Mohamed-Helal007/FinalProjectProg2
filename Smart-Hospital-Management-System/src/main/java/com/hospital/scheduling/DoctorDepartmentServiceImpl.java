package com.hospital.scheduling;

import com.hospital.core.IdGenerator;
import com.hospital.exception.*;
import com.hospital.persistence.Repository;
import com.hospital.validation.*;
import java.math.BigDecimal;
import java.util.List;

public class DoctorDepartmentServiceImpl implements DoctorDepartmentService {
    private final Repository<Department, String> departments;
    private final Repository<Doctor, String> doctors;
    private final Validator<Doctor> validator;

    public DoctorDepartmentServiceImpl(Repository<Department, String> departments,
                                       Repository<Doctor, String> doctors, Validator<Doctor> validator) {
        this.departments = departments;
        this.doctors = doctors;
        this.validator = validator;
    }

    @Override public Department addDepartment(String name, String description) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Department name is required");
        if (departments.findAll().stream().anyMatch(d -> d.getName().equalsIgnoreCase(name.trim()))) {
            throw new IllegalArgumentException("Department already exists: " + name);
        }
        List<String> deptIds = departments.findAll().stream().map(Department::getId).toList();
        Department d = new Department(IdGenerator.nextSequentialId("DEPT-", 1, 2, deptIds), name.trim(), description, true);
        departments.save(d);
        return d;
    }

    @Override public Doctor addDoctor(String fullName, String departmentId, String specialty, BigDecimal fee,
                                      int slotMinutes, DoctorSchedule schedule) {
        requireActiveDepartment(departmentId);
        String id = IdGenerator.nextSequentialId("D-", 101, 3,
                doctors.findAll().stream().map(Doctor::getId).toList());
        Doctor d = new Doctor(id, fullName, departmentId, specialty, fee, slotMinutes, true, schedule);
        ValidationResult result = validator.validate(d);
        if (!result.isValid()) throw new IllegalArgumentException(result.getErrors().toString());
        doctors.save(d);
        return d;
    }

    @Override public void updateSchedule(String doctorId, DoctorSchedule schedule) {
        if (schedule == null || schedule.isEmpty()) throw new IllegalArgumentException("Schedule is required");
        Doctor d = getDoctor(doctorId);
        DoctorSchedule old = d.getSchedule();
        d.updateSchedule(schedule);
        try { doctors.save(d); } catch (StorageException ex) { d.updateSchedule(old); throw ex; }
    }

    @Override public void assignDepartment(String doctorId, String departmentId) {
        requireActiveDepartment(departmentId);
        Doctor d = getDoctor(doctorId);
        String old = d.getDepartmentId();
        d.assignDepartment(departmentId);
        try { doctors.save(d); } catch (StorageException ex) { d.assignDepartment(old); throw ex; }
    }

    @Override public void deactivateDoctor(String doctorId) {
        Doctor d = getDoctor(doctorId);
        boolean old = d.isActive();
        d.deactivate();
        try { doctors.save(d); } catch (StorageException ex) { d.restoreActive(old); throw ex; }
    }

    @Override public Doctor getDoctor(String doctorId) {
        return doctors.findById(doctorId)
                .orElseThrow(() -> new EntityNotFoundException("Doctor not found: " , doctorId));
    }

    @Override public List<Doctor> getDoctorsByDepartment(String departmentId) {
        return doctors.findAll().stream().filter(d -> d.getDepartmentId().equals(departmentId)).toList();
    }

    private void requireActiveDepartment(String id) {
        Department dep = departments.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Department not found: " , id));
        if (!dep.isActive()) throw new IllegalArgumentException("Department is inactive: " + id);
    }
}