package com.pos.data.dao.impl;

import com.pos.data.dao.BranchDAO;
import com.pos.model.Branch;
import java.util.List;

/** Hibernate implementation of {@link BranchDAO} (entity CRUD). */
public class HibernateBranchDAO extends BaseDAO implements BranchDAO {

    @Override
    public void save(Branch b) {
        executeInSession(s -> { s.persist(b); return null; });
    }

    @Override
    public Branch findById(String code) {
        return executeInSession(s -> s.get(Branch.class, code));
    }

    @Override
    public List<Branch> findAll() {
        return executeInSession(s -> s.createQuery("from Branch b order by b.branchCode", Branch.class).getResultList());
    }

    @Override
    public void update(Branch b) {
        executeInSession(s -> { s.merge(b); return null; });
    }

    @Override
    public void delete(String code) {
        executeInSession(s -> {
            Branch b = s.get(Branch.class, code);
            if (b != null) s.remove(b);
            return null;
        });
    }
}
