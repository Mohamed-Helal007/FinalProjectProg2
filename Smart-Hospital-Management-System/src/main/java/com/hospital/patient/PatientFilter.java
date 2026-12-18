package com.hospital.patient;

import com.hospital.core.SearchCriteria;

public class PatientFilter implements SearchCriteria<Patient> {

    private String keyword;
    private String patientId;
    private String fullNameContains;
    private String phone;
    private PatientStatus status;
    private String hasAllergy;
    private Integer minAge;
    private Integer maxAge;

    public PatientFilter withKeyword(String keyword) {
        this.keyword = keyword;
        return this;
    }

    public PatientFilter withPatientId(String patientId) {
        this.patientId = patientId;
        return this;
    }

    public PatientFilter withFullNameContains(String fullNameContains) {
        this.fullNameContains = fullNameContains;
        return this;
    }

    public PatientFilter withPhone(String phone) {
        this.phone = phone;
        return this;
    }

    public PatientFilter withStatus(PatientStatus status) {
        this.status = status;
        return this;
    }

    public PatientFilter withAllergy(String allergy) {
        this.hasAllergy = allergy;
        return this;
    }

    public PatientFilter withAgeRange(Integer minAge, Integer maxAge) {
        this.minAge = minAge;
        this.maxAge = maxAge;
        return this;
    }

    @Override
    public boolean matches(Patient patient) {
        if (patient == null) {
            return false;
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim().toLowerCase();
            String kwDigits = kw.replaceAll("[^0-9]", "");
            boolean matchesId = patient.getId().toLowerCase().contains(kw);
            boolean matchesName = patient.getFullName().toLowerCase().contains(kw);
            boolean matchesPhone = patient.getPhone().toLowerCase().contains(kw)
                    || (!kwDigits.isEmpty() && patient.getPhone().replaceAll("[^0-9]", "").contains(kwDigits));
            if (!matchesId && !matchesName && !matchesPhone) {
                return false;
            }
        }
        if (patientId != null && !patientId.isBlank()
                && !patient.getId().equalsIgnoreCase(patientId.trim())) {
            return false;
        }
        if (fullNameContains != null && !fullNameContains.isBlank()
                && !patient.getFullName().toLowerCase().contains(fullNameContains.trim().toLowerCase())) {
            return false;
        }
        if (phone != null && !phone.isBlank()) {
            String targetDigits = phone.replaceAll("[^0-9]", "");
            String actualDigits = patient.getPhone().replaceAll("[^0-9]", "");
            if (!actualDigits.contains(targetDigits)) {
                return false;
            }
        }
        if (status != null && patient.getStatus() != status) {
            return false;
        }
        if (hasAllergy != null && !hasAllergy.isBlank()) {
            String needle = hasAllergy.trim().toLowerCase();
            boolean found = patient.getAllergies().stream()
                    .anyMatch(a -> a.toLowerCase().contains(needle));
            if (!found) {
                return false;
            }
        }
        int age = patient.getAge();
        if (minAge != null && age < minAge) {
            return false;
        }
        if (maxAge != null && age > maxAge) {
            return false;
        }
        return true;
    }
}
