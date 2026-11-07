package com.aegissoft.aegisai.storage;

import java.util.List;
import java.util.Optional;

/**
 * Generic Repository contract demonstrating Java Generics and Dependency Inversion.
 *
 * @param <T>  Domain entity type
 * @param <ID> Identifier type
 */
public interface Repository<T, ID> {
    void save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    boolean deleteById(ID id);
}
