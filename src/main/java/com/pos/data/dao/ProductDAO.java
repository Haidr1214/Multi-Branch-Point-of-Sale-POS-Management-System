package com.pos.data.dao;

import com.pos.model.Product;
import java.util.List;

/** Persistence operations for {@link Product}s. */
public interface ProductDAO extends GenericDAO<Product, String> {
    List<Product> search(String term);
    List<Product> findByCategory(int categoryId);
}
