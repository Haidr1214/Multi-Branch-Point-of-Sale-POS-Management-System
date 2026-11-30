package com.pos.data.dao;

import java.util.List;

/**
 * Generic CRUD contract shared by all DAOs (DAO pattern).
 *
 * @param <T>  entity type
 * @param <ID> primary key type
 */
public interface GenericDAO<T, ID> {
    void save(T entity);
    T findById(ID id);
    List<T> findAll();
    void update(T entity);
    void delete(ID id);
}
