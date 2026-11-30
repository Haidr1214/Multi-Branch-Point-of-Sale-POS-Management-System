package com.pos.data.dao.impl;

import com.pos.data.dao.UserDAO;
import com.pos.model.*;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** JDBC implementation of {@link UserDAO}. */
public class JdbcUserDAO extends BaseDAO implements UserDAO {
    private static final String COLUMNS = "username, name, email, password_hash, role, branch_code, salary";

    private static User map(ResultSet rs) throws SQLException {
        Role role = Role.valueOf(rs.getString("role"));
        User u = switch (role) {
            case SUPER_ADMIN -> new SuperAdmin();
            case BRANCH_MANAGER -> new BranchManager();
            case DATA_ENTRY_OPERATOR -> new DataEntryOperator();
            case CASHIER -> new Cashier();
        };
        u.setUsername(rs.getString("username"));
        u.setName(rs.getString("name"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setBranchCode(rs.getString("branch_code"));
        u.setSalary(rs.getDouble("salary"));
        return u;
    }

    @Override
    public void save(User u) {
        executeUpdate("INSERT INTO app_user (" + COLUMNS + ") VALUES (?,?,?,?,?,?,?)",
                u.getUsername(), u.getName(), u.getEmail(), u.getPasswordHash(),
                u.getRole().name(), u.getBranchCode(), u.getSalary());
    }

    @Override
    public User findById(String username) {
        return findByUsername(username);
    }

    @Override
    public User findByUsername(String username) {
        return queryOne("SELECT " + COLUMNS + " FROM app_user WHERE username = ?", JdbcUserDAO::map, username);
    }

    @Override
    public List<User> findAll() {
        return executeQuery("SELECT " + COLUMNS + " FROM app_user ORDER BY role, username", JdbcUserDAO::map);
    }

    @Override
    public List<User> findByBranch(String branchCode) {
        return executeQuery("SELECT " + COLUMNS + " FROM app_user WHERE branch_code = ? ORDER BY role, username",
                JdbcUserDAO::map, branchCode);
    }

    @Override
    public int countByBranch(String branchCode) {
        Integer n = queryOne("SELECT COUNT(*) FROM app_user WHERE branch_code = ?", rs -> rs.getInt(1), branchCode);
        return n == null ? 0 : n;
    }

    @Override
    public User findByBranchAndRole(String branchCode, Role role) {
        return queryOne("SELECT " + COLUMNS + " FROM app_user WHERE branch_code = ? AND role = ?",
                JdbcUserDAO::map, branchCode, role.name());
    }

    @Override
    public boolean exists(String username) {
        return exists("SELECT 1 FROM app_user WHERE username = ?", username);
    }

    @Override
    public void update(User u) {
        executeUpdate("UPDATE app_user SET name=?, email=?, password_hash=?, role=?, branch_code=?, salary=? "
                        + "WHERE username=?",
                u.getName(), u.getEmail(), u.getPasswordHash(), u.getRole().name(), u.getBranchCode(),
                u.getSalary(), u.getUsername());
    }

    @Override
    public void delete(String username) {
        executeUpdate("DELETE FROM app_user WHERE username = ?", username);
    }
}
