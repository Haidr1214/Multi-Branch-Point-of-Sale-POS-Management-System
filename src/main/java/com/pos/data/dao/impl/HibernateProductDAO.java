package com.pos.data.dao.impl;

import com.pos.data.dao.ProductDAO;
import com.pos.model.Product;
import java.util.List;

/** Hibernate implementation of {@link ProductDAO}; the category relationship is mapped as an entity. */
public class HibernateProductDAO extends BaseDAO implements ProductDAO {

    @Override
    public void save(Product p) {
        executeInSession(s -> { s.persist(p); return null; });
    }

    @Override
    public Product findById(String id) {
        return executeInSession(s -> s.get(Product.class, id));
    }

    @Override
    public List<Product> findAll() {
        return executeInSession(s -> s.createQuery("from Product p order by p.name", Product.class).getResultList());
    }

    @Override
    public List<Product> search(String term) {
        String like = "%" + term.toLowerCase() + "%";
        return executeInSession(s -> s.createQuery("from Product p where lower(p.name) like :t "
                        + "or lower(p.productId) like :t or lower(p.category.name) like :t order by p.name", Product.class)
                .setParameter("t", like).getResultList());
    }

    @Override
    public List<Product> findByCategory(int categoryId) {
        return executeInSession(s -> s.createQuery("from Product p where p.category.categoryId = :id order by p.name",
                Product.class).setParameter("id", categoryId).getResultList());
    }

    @Override
    public void update(Product p) {
        executeInSession(s -> { s.merge(p); return null; });
    }

    @Override
    public void delete(String id) {
        executeInSession(s -> {
            Product p = s.get(Product.class, id);
            if (p != null) s.remove(p);
            return null;
        });
    }
}
