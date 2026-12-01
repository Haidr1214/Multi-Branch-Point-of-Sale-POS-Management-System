package com.pos.data.dao.impl;

import com.pos.data.dao.CategoryDAO;
import com.pos.model.Category;
import java.sql.ResultSet;
import java.util.List;

/** JDBC twin of {@link HibernateCategoryDAO}. */
public class JdbcCategoryDAO extends BaseDAO implements CategoryDAO {
    private static Category map(ResultSet rs) throws java.sql.SQLException {
        return new Category(rs.getInt("category_id"), rs.getString("name"));
    }

    @Override
    public void save(Category c) {
        executeUpdate("INSERT INTO category (name) VALUES (?)", c.getName());
        Category saved = findByName(c.getName());
        if (saved != null) c.setCategoryId(saved.getCategoryId());
    }

    @Override
    public Category findById(Integer id) {
        return queryOne("SELECT category_id, name FROM category WHERE category_id = ?", JdbcCategoryDAO::map, id);
    }

    @Override
    public Category findByName(String name) {
        return queryOne("SELECT category_id, name FROM category WHERE LOWER(name) = LOWER(?)", JdbcCategoryDAO::map, name);
    }

    @Override
    public List<Category> findAll() {
        return executeQuery("SELECT category_id, name FROM category ORDER BY name", JdbcCategoryDAO::map);
    }

    @Override
    public void update(Category c) {
        executeUpdate("UPDATE category SET name = ? WHERE category_id = ?", c.getName(), c.getCategoryId());
    }

    @Override
    public void delete(Integer id) {
        executeUpdate("DELETE FROM category WHERE category_id = ?", id);
    }
}
