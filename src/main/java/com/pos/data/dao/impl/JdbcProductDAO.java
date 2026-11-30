package com.pos.data.dao.impl;

import com.pos.data.dao.ProductDAO;
import com.pos.model.Product;
import java.util.List;

/** JDBC twin of {@link HibernateProductDAO}. */
public class JdbcProductDAO extends BaseDAO implements ProductDAO {
    private static final String SELECT = "SELECT " + PRODUCT_COLUMNS + " FROM " + PRODUCT_JOIN + " ";

    @Override
    public void save(Product p) {
        executeUpdate("INSERT INTO product (product_id, name, category_id, original_price, sale_price, "
                        + "price_by_unit, price_by_carton) VALUES (?,?,?,?,?,?,?)",
                p.getProductId(), p.getName(), p.getCategory().getCategoryId(), p.getOriginalPrice(),
                p.getSalePrice(), p.getPriceByUnit(), p.getPriceByCarton());
    }

    @Override
    public Product findById(String id) {
        return queryOne(SELECT + "WHERE p.product_id = ?", BaseDAO::mapProduct, id);
    }

    @Override
    public List<Product> findAll() {
        return executeQuery(SELECT + "ORDER BY p.name", BaseDAO::mapProduct);
    }

    @Override
    public List<Product> search(String term) {
        String like = "%" + term.toLowerCase() + "%";
        return executeQuery(SELECT + "WHERE LOWER(p.name) LIKE ? OR LOWER(p.product_id) LIKE ? "
                + "OR LOWER(c.name) LIKE ? ORDER BY p.name", BaseDAO::mapProduct, like, like, like);
    }

    @Override
    public List<Product> findByCategory(int categoryId) {
        return executeQuery(SELECT + "WHERE p.category_id = ? ORDER BY p.name", BaseDAO::mapProduct, categoryId);
    }

    @Override
    public void update(Product p) {
        executeUpdate("UPDATE product SET name=?, category_id=?, original_price=?, sale_price=?, "
                        + "price_by_unit=?, price_by_carton=? WHERE product_id=?",
                p.getName(), p.getCategory().getCategoryId(), p.getOriginalPrice(), p.getSalePrice(),
                p.getPriceByUnit(), p.getPriceByCarton(), p.getProductId());
    }

    @Override
    public void delete(String id) {
        executeUpdate("DELETE FROM product WHERE product_id = ?", id);
    }
}
