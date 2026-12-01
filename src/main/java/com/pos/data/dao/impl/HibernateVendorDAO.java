package com.pos.data.dao.impl;

import com.pos.data.dao.VendorDAO;
import com.pos.model.Vendor;
import java.util.List;

/** Hibernate implementation of {@link VendorDAO}; the vendor-product many-to-many is mapped on the entity. */
public class HibernateVendorDAO extends BaseDAO implements VendorDAO {

    @Override
    public void save(Vendor v) {
        executeInSession(s -> { s.persist(v); return null; });
    }

    @Override
    public Vendor findById(String id) {
        return executeInSession(s -> s.get(Vendor.class, id));
    }

    @Override
    public List<Vendor> findAll() {
        return executeInSession(s -> s.createQuery("select distinct v from Vendor v order by v.name", Vendor.class)
                .getResultList());
    }

    @Override
    public void update(Vendor v) {
        executeInSession(s -> { s.merge(v); return null; });
    }

    @Override
    public void delete(String id) {
        executeInSession(s -> {
            Vendor v = s.get(Vendor.class, id);
            if (v != null) s.remove(v);
            return null;
        });
    }
}
