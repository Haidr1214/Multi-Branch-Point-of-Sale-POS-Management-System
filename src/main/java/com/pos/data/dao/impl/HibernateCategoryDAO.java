package com.pos.data.dao.impl;

import com.pos.data.dao.CategoryDAO;
import com.pos.model.Category;
import java.util.List;

/** Hibernate implementation of {@link CategoryDAO}. */
public class HibernateCategoryDAO extends BaseDAO implements CategoryDAO {

    @Override
    public void save(Category c) {
        executeInSession(s -> { s.persist(c); return null; });
    }

    @Override
    public Category findById(Integer id) {
        return executeInSession(s -> s.get(Category.class, id));
    }

    @Override
    public Category findByName(String name) {
        return executeInSession(s -> s.createQuery("from Category c where lower(c.name) = :n", Category.class)
                .setParameter("n", name.toLowerCase()).uniqueResultOptional().orElse(null));
    }

    @Override
    public List<Category> findAll() {
        return executeInSession(s -> s.createQuery("from Category c order by c.name", Category.class).getResultList());
    }

    @Override
    public void update(Category c) {
        executeInSession(s -> { s.merge(c); return null; });
    }

    @Override
    public void delete(Integer id) {
        executeInSession(s -> {
            Category c = s.get(Category.class, id);
            if (c != null) s.remove(c);
            return null;
        });
    }
}
