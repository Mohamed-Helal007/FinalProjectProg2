package com.hospital.core;

import java.util.Objects;

@FunctionalInterface
public interface SearchCriteria<T> {
    boolean matches(T item);

    default SearchCriteria<T> and(SearchCriteria<T> other) {
        Objects.requireNonNull(other);
        return item -> this.matches(item) && other.matches(item);
    }

    default SearchCriteria<T> or(SearchCriteria<T> other) {
        Objects.requireNonNull(other);
        return item -> this.matches(item) || other.matches(item);
    }
}
