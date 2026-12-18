package com.hospital.persistence;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

public final class DataLoadReport {

    private final Path filePath;
    private final int loadedCount;
    private final List<String> quarantinedRows;
    private final boolean recoveredFromBackup;

    public DataLoadReport(Path filePath, int loadedCount, List<String> quarantinedRows, boolean recoveredFromBackup) {
        this.filePath = filePath;
        this.loadedCount = loadedCount;
        this.quarantinedRows = quarantinedRows == null
                ? List.of()
                : Collections.unmodifiableList(List.copyOf(quarantinedRows));
        this.recoveredFromBackup = recoveredFromBackup;
    }

    public Path getFilePath() {
        return filePath;
    }

    public int getLoadedCount() {
        return loadedCount;
    }

    public int getQuarantinedCount() {
        return quarantinedRows.size();
    }

    public List<String> getQuarantinedRows() {
        return quarantinedRows;
    }

    public boolean isRecoveredFromBackup() {
        return recoveredFromBackup;
    }

    public boolean hasWarnings() {
        return recoveredFromBackup || !quarantinedRows.isEmpty();
    }
}
