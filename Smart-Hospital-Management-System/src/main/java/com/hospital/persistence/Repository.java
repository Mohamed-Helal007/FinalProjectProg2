package com.hospital.persistence;

import com.hospital.core.Identifiable;

import java.util.List;
import java.util.Optional;

public interface Repository<T extends Identifiable<ID>, ID> {

    Optional<T> findById(ID id);

    List<T> findAll();

    void save(T entity);

    void saveAll(List<T> entities);

    boolean deleteById(ID id);

    boolean existsById(ID id);

    long count();
}
