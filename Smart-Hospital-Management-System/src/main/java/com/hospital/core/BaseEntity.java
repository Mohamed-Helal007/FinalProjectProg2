package com.hospital.core;

import java.time.LocalDateTime;
import java.util.Objects;

public abstract class BaseEntity implements Identifiable<String> {

    private final String id;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private long version;

    protected BaseEntity(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Entity ID must not be null or blank.");
        }
        this.id = id.trim();
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        this.version = 1L;
    }

    @Override
    public String getId() {
        return id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public long getVersion() {
        return version;
    }

    public void touch() {
        this.updatedAt = LocalDateTime.now();
        this.version++;
    }

    public void restoreAuditMetadata(LocalDateTime createdAt, LocalDateTime updatedAt, long version) {
        if (createdAt != null) {
            this.createdAt = createdAt;
        }
        if (updatedAt != null) {
            this.updatedAt = updatedAt;
        }
        if (version > 0) {
            this.version = version;
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        BaseEntity other = (BaseEntity) obj;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
