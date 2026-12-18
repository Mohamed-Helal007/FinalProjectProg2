package com.hospital.core;

import com.hospital.exception.StorageException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class TransactionCoordinator {

    private final Map<TransactionalRepository, Object> activeSnapshots = new LinkedHashMap<>();
    private boolean active = false;

    public void begin(TransactionalRepository... repositories) {
        if (active) {
            throw new IllegalStateException("A transaction is already active on this coordinator.");
        }
        activeSnapshots.clear();
        if (repositories != null) {
            for (TransactionalRepository repo : repositories) {
                if (repo != null && !activeSnapshots.containsKey(repo)) {
                    activeSnapshots.put(repo, repo.captureSnapshot());
                }
            }
        }
        active = true;
    }

    public void commit() {
        activeSnapshots.clear();
        active = false;
    }

    public void rollbackAll() {
        List<Throwable> rollbackErrors = new ArrayList<>();
        List<Map.Entry<TransactionalRepository, Object>> entries = new ArrayList<>(activeSnapshots.entrySet());
        for (int i = entries.size() - 1; i >= 0; i--) {
            Map.Entry<TransactionalRepository, Object> entry = entries.get(i);
            try {
                entry.getKey().restoreSnapshot(entry.getValue());
            } catch (RuntimeException ex) {
                rollbackErrors.add(ex);
            }
        }
        activeSnapshots.clear();
        active = false;
        if (!rollbackErrors.isEmpty()) {
            StorageException failure = new StorageException(
                    "Transaction rollback encountered an error while restoring repository state.",
                    rollbackErrors.get(0));
            for (int i = 1; i < rollbackErrors.size(); i++) {
                failure.addSuppressed(rollbackErrors.get(i));
            }
            throw failure;
        }
    }

    public <R> R executeInTransaction(List<? extends TransactionalRepository> participants, Supplier<R> work) {
        if (work == null) {
            throw new IllegalArgumentException("Transaction work must not be null.");
        }
        TransactionalRepository[] array = participants == null
                ? new TransactionalRepository[0]
                : participants.toArray(new TransactionalRepository[0]);
        begin(array);
        try {
            R result = work.get();
            commit();
            return result;
        } catch (RuntimeException ex) {
            try {
                rollbackAll();
            } catch (RuntimeException rollbackEx) {
                ex.addSuppressed(rollbackEx);
            }
            throw ex;
        }
    }

    public void executeInTransaction(List<? extends TransactionalRepository> participants, Runnable work) {
        executeInTransaction(participants, () -> {
            work.run();
            return null;
        });
    }
}
