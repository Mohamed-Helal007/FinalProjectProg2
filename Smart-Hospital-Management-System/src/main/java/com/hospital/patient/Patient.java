package com.hospital.patient;

import com.hospital.core.BaseEntity;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Patient extends BaseEntity {

    private String fullName;
    private String phone;
    private String address;
    private LocalDate dateOfBirth;
    private String emergencyContact;
    private final List<String> allergies;
    private PatientStatus status;
    private LocalDate lastVisitDate;

    public Patient(String patientId,
                   String fullName,
                   String phone,
                   String address,
                   LocalDate dateOfBirth,
                   String emergencyContact,
                   List<String> allergies) {
        super(patientId);
        this.fullName = fullName == null ? "" : fullName.trim();
        this.phone = phone == null ? "" : phone.trim();
        this.address = address == null ? "" : address.trim();
        this.dateOfBirth = dateOfBirth;
        this.emergencyContact = emergencyContact == null ? "" : emergencyContact.trim();
        this.allergies = new ArrayList<>();
        replaceAllergies(allergies);
        this.status = PatientStatus.ACTIVE;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName == null ? "" : fullName.trim();
        touch();
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone == null ? "" : phone.trim();
        touch();
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address == null ? "" : address.trim();
        touch();
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
        touch();
    }

    public int getAge() {
        if (dateOfBirth == null || dateOfBirth.isAfter(LocalDate.now())) {
            return 0;
        }
        return Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public void setEmergencyContact(String emergencyContact) {
        this.emergencyContact = emergencyContact == null ? "" : emergencyContact.trim();
        touch();
    }

    public List<String> getAllergies() {
        return Collections.unmodifiableList(allergies);
    }

    public void setAllergies(List<String> newAllergies) {
        replaceAllergies(newAllergies);
        touch();
    }

    private void replaceAllergies(List<String> newAllergies) {
        this.allergies.clear();
        if (newAllergies != null) {
            for (String allergy : newAllergies) {
                if (allergy != null && !allergy.isBlank()) {
                    this.allergies.add(allergy.trim());
                }
            }
        }
    }

    public PatientStatus getStatus() {
        return status;
    }

    public void activate() {
        this.status = PatientStatus.ACTIVE;
        touch();
    }

    public void deactivate() {
        this.status = PatientStatus.INACTIVE;
        touch();
    }

    public LocalDate getLastVisitDate() {
        return lastVisitDate;
    }

    public void recordVisitDate(LocalDate visitDate) {
        if (visitDate != null) {
            this.lastVisitDate = visitDate;
            touch();
        }
    }
}
