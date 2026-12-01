package com.pos.business.service;

import com.pos.model.Category;
import com.pos.model.Product;
import java.util.List;

/** Product and category management (Data Entry Operator) and product lookup (all roles). */
public interface ProductService {
    /** Adds a product and records its opening stock in the current user's branch. */
    void addProduct(Product p, int initialQuantity);
    void updateProduct(Product p);
    void deleteProduct(String id);
    Product getProduct(String id);
    List<Product> listProducts();

    /** @param term name, id or category text; blank returns all products */
    List<Product> search(String term);
    List<Product> getByCategory(Category cat);
    List<Category> listCategories();
    Category addCategory(String name);
}
