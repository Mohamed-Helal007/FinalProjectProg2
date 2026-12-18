package com.hospital.reporting;

import java.util.List;

public interface ReportService {
    List<String> generateReport(ReportCriteria criteria);
}
