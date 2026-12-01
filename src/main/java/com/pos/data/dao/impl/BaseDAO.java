package com.pos.data.dao.impl;

import com.pos.data.config.DBConnection;
import com.pos.data.config.DatabaseUtils;
import com.pos.data.config.HibernateUtil;
import com.pos.data.config.TransactionManager;
import com.pos.data.dao.DataAccessException;
import com.pos.model.Category;
import com.pos.model.Product;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Function;
import org.hibernate.Session;
import org.hibernate.Transaction;

/**
 * Common plumbing for all DAO implementations: parameterized JDBC helpers that join the
 * thread's active transaction (if any), plus a helper that runs Hibernate work in a session.
 * Every statement uses {@link PreparedStatement} parameters, never string concatenation of values.
 */
public abstract class BaseDAO {

    /** Maps the current row of a result set to an object. */
    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    @FunctionalInterface
    private interface ConnectionWork<R> {
        R apply(Connection c) throws SQLException;
    }

    /** Column list that {@link #mapProduct(ResultSet)} expects. */
    protected static final String PRODUCT_COLUMNS =
            "p.product_id, p.name AS product_name, p.category_id, c.name AS category_name, "
                    + "p.original_price, p.sale_price, p.price_by_unit, p.price_by_carton";
    /** Join that provides the columns of {@link #PRODUCT_COLUMNS}. */
    protected static final String PRODUCT_JOIN =
            "product p JOIN category c ON c.category_id = p.category_id";

    /** Maps a row selected with {@link #PRODUCT_COLUMNS} to a {@link Product}. */
    protected static Product mapProduct(ResultSet rs) throws SQLException {
        return new Product(rs.getString("product_id"), rs.getString("product_name"),
                new Category(rs.getInt("category_id"), rs.getString("category_name")),
                rs.getDouble("original_price"), rs.getDouble("sale_price"),
                rs.getDouble("price_by_unit"), rs.getDouble("price_by_carton"));
    }

    private <R> R withConnection(ConnectionWork<R> work) {
        Connection active = TransactionManager.currentConnection();
        Connection c = active != null ? active : DBConnection.getInstance().getConnection();
        try {
            return work.apply(c);
        } catch (SQLException e) {
            throw new DataAccessException("Database error: " + e.getMessage(), e);
        } finally {
            if (active == null) DatabaseUtils.closeQuietly(c);
        }
    }

    private static void bind(PreparedStatement st, Object[] params) throws SQLException {
        if (params == null) return;
        for (int i = 0; i < params.length; i++) {
            st.setObject(i + 1, params[i]);
        }
    }

    /** Runs a parameterized query and maps every row. */
    protected <T> List<T> executeQuery(String sql, RowMapper<T> mapper, Object... params) {
        return withConnection(c -> {
            try (PreparedStatement st = c.prepareStatement(sql)) {
                bind(st, params);
                try (ResultSet rs = st.executeQuery()) {
                    List<T> out = new ArrayList<>();
                    while (rs.next()) out.add(mapper.map(rs));
                    return out;
                }
            }
        });
    }

    /** Runs a query and returns the first row, or null. */
    protected <T> T queryOne(String sql, RowMapper<T> mapper, Object... params) {
        List<T> rows = executeQuery(sql, mapper, params);
        return rows.isEmpty() ? null : rows.get(0);
    }

    /** Runs an INSERT / UPDATE / DELETE and returns the affected row count. */
    protected int executeUpdate(String sql, Object... params) {
        return withConnection(c -> {
            try (PreparedStatement st = c.prepareStatement(sql)) {
                bind(st, params);
                return st.executeUpdate();
            }
        });
    }

    /** Runs the same statement for many parameter sets as one batch. */
    protected int[] executeBatchUpdate(String sql, List<Object[]> batch) {
        return withConnection(c -> {
            try (PreparedStatement st = c.prepareStatement(sql)) {
                for (Object[] params : batch) {
                    bind(st, params);
                    st.addBatch();
                }
                return st.executeBatch();
            }
        });
    }

    /** Runs the work in one JDBC transaction (joins an active one). */
    protected <T> T executeTransaction(Callable<T> work) {
        return new TransactionManager().execute(work);
    }

    /** @return true if the query returns at least one row */
    protected boolean exists(String sql, Object... params) {
        return !executeQuery(sql, rs -> 1, params).isEmpty();
    }

    /** @return the number of rows in a known table */
    protected int getCount(String table) {
        switch (table) {
            case DatabaseUtils.TABLE_BRANCH, DatabaseUtils.TABLE_USER, DatabaseUtils.TABLE_CATEGORY,
                 DatabaseUtils.TABLE_PRODUCT, DatabaseUtils.TABLE_INVENTORY, DatabaseUtils.TABLE_VENDOR,
                 DatabaseUtils.TABLE_SALE, DatabaseUtils.TABLE_SALE_ITEM, DatabaseUtils.TABLE_STOCK_MOVEMENT -> { }
            default -> throw new IllegalArgumentException("Unknown table: " + table);
        }
        Integer n = queryOne("SELECT COUNT(*) FROM " + table, rs -> rs.getInt(1));
        return n == null ? 0 : n;
    }

    /** Runs Hibernate work in a session and transaction (commit, or rollback on error). */
    protected <R> R executeInSession(Function<Session, R> work) {
        Session session = null;
        Transaction tx = null;
        try {
            session = HibernateUtil.openSession();
            tx = session.beginTransaction();
            R result = work.apply(session);
            tx.commit();
            return result;
        } catch (RuntimeException e) {
            if (tx != null && tx.isActive()) {
                try { tx.rollback(); } catch (RuntimeException ignored) { /* original error is more useful */ }
            }
            if (e instanceof DataAccessException dae) throw dae;
            throw new DataAccessException("Hibernate error: " + e.getMessage(), e);
        } finally {
            if (session != null) session.close();
        }
    }
}
