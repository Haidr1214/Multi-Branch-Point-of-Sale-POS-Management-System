package com.pos.data.dao;

import com.pos.model.Category;

/** Persistence operations for {@link Category}s. */
public interface CategoryDAO extends GenericDAO<Category, Integer> {
    Category findByName(String name);
}
