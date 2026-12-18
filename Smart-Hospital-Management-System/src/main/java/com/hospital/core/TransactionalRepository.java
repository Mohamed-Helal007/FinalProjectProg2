package com.hospital.core;

public interface TransactionalRepository {

    Object captureSnapshot();
    void restoreSnapshot(Object snapshot);
}
