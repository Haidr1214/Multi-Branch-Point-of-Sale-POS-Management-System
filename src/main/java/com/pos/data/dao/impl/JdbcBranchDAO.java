package com.pos.data.dao.impl;

import com.pos.data.dao.BranchDAO;
import com.pos.model.Branch;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** JDBC twin of {@link HibernateBranchDAO}; used when Hibernate is unavailable. */
public class JdbcBranchDAO extends BaseDAO implements BranchDAO {
    private static final String COLUMNS = "branch_code, name, city, address, phone, is_active";

    private static Branch map(ResultSet rs) throws SQLException {
        Branch b = new Branch(rs.getString("branch_code"), rs.getString("name"), rs.getString("city"),
                rs.getString("address"), rs.getString("phone"));
        b.setActive(rs.getBoolean("is_active"));
        return b;
    }

    @Override
    public void save(Branch b) {
        executeUpdate("INSERT INTO branch (" + COLUMNS + ") VALUES (?,?,?,?,?,?)", b.getBranchCode(), b.getName(),
                b.getCity(), b.getAddress(), b.getPhone(), b.isActive());
    }

    @Override
    public Branch findById(String code) {
        return queryOne("SELECT " + COLUMNS + " FROM branch WHERE branch_code = ?", JdbcBranchDAO::map, code);
    }

    @Override
    public List<Branch> findAll() {
        return executeQuery("SELECT " + COLUMNS + " FROM branch ORDER BY branch_code", JdbcBranchDAO::map);
    }

    @Override
    public void update(Branch b) {
        executeUpdate("UPDATE branch SET name=?, city=?, address=?, phone=?, is_active=? WHERE branch_code=?",
                b.getName(), b.getCity(), b.getAddress(), b.getPhone(), b.isActive(), b.getBranchCode());
    }

    @Override
    public void delete(String code) {
        executeUpdate("DELETE FROM branch WHERE branch_code = ?", code);
    }
}
