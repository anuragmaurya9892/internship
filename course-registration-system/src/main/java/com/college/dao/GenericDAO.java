package com.college.dao;

import java.util.List;
import java.util.Optional;

/**
 * Generic DAO contract demonstrating Java Generics across persistence classes.
 *
 * @param <T>  entity type
 * @param <ID> primary key type
 */
public interface GenericDAO<T, ID> {

    Optional<T> findById(ID id);

    List<T> findAll();

    int save(T entity);

    boolean update(T entity);

    boolean delete(ID id);
}
