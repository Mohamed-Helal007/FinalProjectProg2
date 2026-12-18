package com.hospital.patient;

import com.hospital.core.PageRequest;
import com.hospital.core.PagedResult;
import com.hospital.persistence.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class PatientDirectoryServiceImpl implements PatientDirectoryService {

    private final Repository<Patient, String> patientRepository;

    public PatientDirectoryServiceImpl(Repository<Patient, String> patientRepository) {
        this.patientRepository = Objects.requireNonNull(patientRepository, "Patient repository must not be null.");
    }

    @Override
    public PagedResult<Patient> search(PatientFilter filter, PageRequest pageRequest) {
        PageRequest effectivePage = pageRequest == null ? PageRequest.of(0, 20) : pageRequest;
        List<Patient> matched = new ArrayList<>();
        for (Patient patient : patientRepository.findAll()) {
            if (filter == null || filter.matches(patient)) {
                matched.add(patient);
            }
        }

        Comparator<Patient> comparator = resolveComparator(effectivePage.getSortBy());
        if (!effectivePage.isAscending()) {
            comparator = comparator.reversed();
        }
        matched.sort(comparator);

        int totalItems = matched.size();
        int fromIndex = effectivePage.getPage() * effectivePage.getPageSize();
        if (fromIndex >= totalItems) {
            return new PagedResult<>(List.of(), effectivePage.getPage(), effectivePage.getPageSize(), totalItems);
        }
        int toIndex = Math.min(fromIndex + effectivePage.getPageSize(), totalItems);
        return new PagedResult<>(
                matched.subList(fromIndex, toIndex),
                effectivePage.getPage(),
                effectivePage.getPageSize(),
                totalItems
        );
    }

    @Override
    public List<Patient> findAllActive() {
        List<Patient> active = new ArrayList<>();
        for (Patient patient : patientRepository.findAll()) {
            if (patient.getStatus() == PatientStatus.ACTIVE) {
                active.add(patient);
            }
        }
        return active;
    }

    @Override
    public long countPatients() {
        return patientRepository.count();
    }

    private Comparator<Patient> resolveComparator(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return Comparator.comparing(Patient::getId);
        }
        return switch (sortBy.trim().toLowerCase()) {
            case "fullname", "name" -> Comparator.comparing(p -> p.getFullName().toLowerCase());
            case "age" -> Comparator.comparingInt(Patient::getAge);
            case "status" -> Comparator.comparing(p -> p.getStatus().name());
            case "lastvisitdate", "lastvisit" -> Comparator.comparing(
                    Patient::getLastVisitDate,
                    Comparator.nullsLast(LocalDate::compareTo));
            default -> Comparator.comparing(Patient::getId);
        };
    }
}
