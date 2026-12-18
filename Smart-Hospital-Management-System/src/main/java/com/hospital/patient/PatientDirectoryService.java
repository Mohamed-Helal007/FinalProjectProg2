package com.hospital.patient;

import com.hospital.core.PageRequest;
import com.hospital.core.PagedResult;

import java.util.List;

public interface PatientDirectoryService {

    PagedResult<Patient> search(PatientFilter filter, PageRequest pageRequest);

    List<Patient> findAllActive();

    long countPatients();
}
