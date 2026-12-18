package com.hospital.persistence;

import com.hospital.scheduling.*;
import java.nio.file.Path;
import java.util.List;


public class CsvDepartmentRepository extends AbstractCsvRepository<Department, String> {
    public CsvDepartmentRepository(Path dataDir) {
        super(dataDir.resolve("departments.csv"));
        loadAll();
    }
    @Override protected List<String> getHeaders() {
        return List.of("departmentId", "name", "description", "active");
    }
    @Override protected List<String> toRow(Department x) {
        return List.of(x.getId(), x.getName(), x.getDescription() == null ? "" : x.getDescription(), String.valueOf(x.isActive()));
    }
    @Override protected Department fromRow(List<String> r) {
        return new Department(r.get(0), r.get(1), r.get(2), Boolean.parseBoolean(r.get(3)));
    }
}
