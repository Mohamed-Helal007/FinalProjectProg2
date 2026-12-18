package com.hospital.persistence;

import com.hospital.core.Identifiable;
import com.hospital.core.TransactionalRepository;
import com.hospital.exception.StorageException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public abstract class AbstractCsvRepository<T extends Identifiable<ID>, ID>
        implements Repository<T, ID>, TransactionalRepository {

    protected final Path filePath;
    protected final CsvCodec codec;
    protected final Map<ID, T> cache = new LinkedHashMap<>();
    private DataLoadReport lastLoadReport;

    protected AbstractCsvRepository(Path filePath) {
        this(filePath, new CsvCodec(), true);
    }

    protected AbstractCsvRepository(Path filePath, CsvCodec codec, boolean loadOnInit) {
        if (filePath == null) {
            throw new IllegalArgumentException("CSV file path must not be null.");
        }
        this.filePath = filePath;
        this.codec = codec == null ? new CsvCodec() : codec;
        if (loadOnInit) {
            loadAll();
        }
    }

    protected abstract List<String> getHeaders();

    protected abstract List<String> toRow(T entity);

    protected abstract T fromRow(List<String> fields);

    protected T copyEntity(T entity) {
        return entity;
    }

    public Path getFilePath() {
        return filePath;
    }

    public DataLoadReport getLastLoadReport() {
        return lastLoadReport;
    }

    public final DataLoadReport loadAll() {
        Path backupPath = getBackupPath();
        boolean recoveredFromBackup = false;
        String rawContent;

        try {
            if (Files.exists(filePath)) {
                if (!Files.isReadable(filePath)) {
                    throw new IOException("Primary CSV file is not readable: " + filePath);
                }
                rawContent = Files.readString(filePath, StandardCharsets.UTF_8);
            } else if (Files.exists(backupPath) && Files.isReadable(backupPath)) {
                rawContent = Files.readString(backupPath, StandardCharsets.UTF_8);
                Files.createDirectories(filePath.toAbsolutePath().getParent());
                Files.copy(backupPath, filePath, StandardCopyOption.REPLACE_EXISTING);
                recoveredFromBackup = true;
            } else {
                initializeEmptyFile();
                cache.clear();
                lastLoadReport = new DataLoadReport(filePath, 0, List.of(), false);
                return lastLoadReport;
            }
        } catch (IOException primaryEx) {
            if (Files.exists(backupPath) && Files.isReadable(backupPath)) {
                try {
                    rawContent = Files.readString(backupPath, StandardCharsets.UTF_8);
                    recoveredFromBackup = true;
                } catch (IOException backupEx) {
                    StorageException error = new StorageException(
                            "Failed to access primary CSV and backup file: " + filePath, primaryEx);
                    error.addSuppressed(backupEx);
                    throw error;
                }
            } else {
                throw new StorageException("Cannot access CSV data file: " + filePath, primaryEx);
            }
        }

        return parseAndPopulateCache(rawContent, recoveredFromBackup);
    }

    private DataLoadReport parseAndPopulateCache(String rawContent, boolean recoveredFromBackup) {
        List<String> expectedHeaders = getHeaders();
        List<String> records = codec.splitLogicalRecords(rawContent);
        Map<ID, T> loaded = new LinkedHashMap<>();
        List<String> quarantined = new ArrayList<>();

        if (records.isEmpty()) {
            initializeEmptyFile();
            cache.clear();
            lastLoadReport = new DataLoadReport(filePath, 0, List.of(), recoveredFromBackup);
            return lastLoadReport;
        }

        try {
            List<String> actualHeaders = codec.parseLine(records.get(0), expectedHeaders.size());
            if (!actualHeaders.equals(expectedHeaders)) {
                quarantined.add("Line 1 (Header mismatch): expected " + expectedHeaders + " but got " + actualHeaders);
            }
        } catch (RuntimeException ex) {
            throw new StorageException("Corrupted CSV header in file: " + filePath + " (" + ex.getMessage() + ")", ex);
        }

        for (int i = 1; i < records.size(); i++) {
            String rowText = records.get(i);
            int lineNumber = i + 1;
            try {
                List<String> fields = codec.parseLine(rowText, expectedHeaders.size());
                T entity = fromRow(fields);
                if (entity == null || entity.getId() == null) {
                    throw new IllegalArgumentException("Deserialized entity or ID is null.");
                }
                loaded.put(entity.getId(), entity);
            } catch (RuntimeException ex) {
                quarantined.add("Line " + lineNumber + ": " + ex.getMessage() + " | raw=" + rowText);
            }
        }

        cache.clear();
        cache.putAll(loaded);
        lastLoadReport = new DataLoadReport(filePath, loaded.size(), quarantined, recoveredFromBackup);
        return lastLoadReport;
    }

    private void initializeEmptyFile() {
        try {
            Path parent = filePath.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            String headerLine = codec.escapeRow(getHeaders()) + System.lineSeparator();
            writeContentToPath(filePath, headerLine);
        } catch (IOException ex) {
            throw new StorageException("Failed to initialize CSV file: " + filePath, ex);
        }
    }

    @Override
    public Optional<T> findById(ID id) {
        if (id == null) {
            return Optional.empty();
        }
        T entity = cache.get(id);
        return Optional.ofNullable(entity == null ? null : copyEntity(entity));
    }

    @Override
    public List<T> findAll() {
        List<T> result = new ArrayList<>(cache.size());
        for (T entity : cache.values()) {
            result.add(copyEntity(entity));
        }
        return Collections.unmodifiableList(result);
    }

    @Override
    public void save(T entity) {
        if (entity == null || entity.getId() == null) {
            throw new IllegalArgumentException("Cannot save null entity or entity with null ID.");
        }
        Map<ID, T> previous = snapshotMap(cache);
        cache.put(entity.getId(), copyEntity(entity));
        try {
            persistCacheToDisk();
        } catch (RuntimeException ex) {
            cache.clear();
            cache.putAll(previous);
            throw ex;
        }
    }

    @Override
    public void saveAll(List<T> entities) {
        if (entities == null) {
            throw new IllegalArgumentException("Entity list must not be null.");
        }
        Map<ID, T> previous = snapshotMap(cache);
        for (T entity : entities) {
            if (entity == null || entity.getId() == null) {
                cache.clear();
                cache.putAll(previous);
                throw new IllegalArgumentException("Cannot save null entity or entity with null ID.");
            }
            cache.put(entity.getId(), copyEntity(entity));
        }
        try {
            persistCacheToDisk();
        } catch (RuntimeException ex) {
            cache.clear();
            cache.putAll(previous);
            throw ex;
        }
    }

    @Override
    public boolean deleteById(ID id) {
        if (id == null || !cache.containsKey(id)) {
            return false;
        }
        Map<ID, T> previous = snapshotMap(cache);
        cache.remove(id);
        try {
            persistCacheToDisk();
            return true;
        } catch (RuntimeException ex) {
            cache.clear();
            cache.putAll(previous);
            throw ex;
        }
    }

    @Override
    public boolean existsById(ID id) {
        return id != null && cache.containsKey(id);
    }

    @Override
    public long count() {
        return cache.size();
    }

    @Override
    public Object captureSnapshot() {
        return snapshotMap(cache);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void restoreSnapshot(Object snapshot) {
        if (!(snapshot instanceof Map<?, ?>)) {
            throw new IllegalArgumentException("Invalid repository snapshot object.");
        }
        Map<ID, T> restored = snapshotMap((Map<ID, T>) snapshot);
        cache.clear();
        cache.putAll(restored);
        persistCacheToDisk();
    }

    private Map<ID, T> snapshotMap(Map<ID, T> source) {
        Map<ID, T> copy = new LinkedHashMap<>(source.size());
        for (Map.Entry<ID, T> entry : source.entrySet()) {
            copy.put(entry.getKey(), copyEntity(entry.getValue()));
        }
        return copy;
    }

    protected final void persistCacheToDisk() {
        Path absTarget = filePath.toAbsolutePath();
        Path parent = absTarget.getParent();
        Path tempPath = getTempPath();
        Path backupPath = getBackupPath();

        StringBuilder content = new StringBuilder();
        content.append(codec.escapeRow(getHeaders())).append(System.lineSeparator());
        for (T entity : cache.values()) {
            content.append(codec.escapeRow(toRow(entity))).append(System.lineSeparator());
        }

        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            writeContentToPath(tempPath, content.toString());

            if (Files.exists(absTarget)) {
                Files.copy(absTarget, backupPath, StandardCopyOption.REPLACE_EXISTING);
            }
            try {
                Files.move(tempPath, absTarget, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(tempPath, absTarget, StandardCopyOption.REPLACE_EXISTING);
            }
            Files.copy(absTarget, backupPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            try {
                Files.deleteIfExists(tempPath);
            } catch (IOException cleanupEx) {
                ex.addSuppressed(cleanupEx);
            }
            throw new StorageException("Failed to save CSV data safely to " + filePath, ex);
        }
    }

    protected void writeContentToPath(Path target, String content) throws IOException {
        Files.writeString(target, content, StandardCharsets.UTF_8);
    }

    public Path getTempPath() {
        return filePath.toAbsolutePath().resolveSibling(filePath.getFileName() + ".tmp");
    }

    public Path getBackupPath() {
        return filePath.toAbsolutePath().resolveSibling(filePath.getFileName() + ".bak");
    }
}
