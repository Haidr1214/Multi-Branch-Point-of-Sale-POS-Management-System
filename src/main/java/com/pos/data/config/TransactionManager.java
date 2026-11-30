package com.pos.data.config;

import com.pos.data.dao.DataAccessException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.Callable;

/**
 * Programmatic JDBC transaction control (begin / commit / rollback). The active
 * connection is bound to the current thread so every DAO call made inside
 * {@link #execute(Callable)} joins the same transaction.
 */
public class TransactionManager {
    private static final ThreadLocal<Connection> CURRENT = new ThreadLocal<>();

    /** @return the connection of the transaction running on this thread, or null */
    public static Connection currentConnection() {
        return CURRENT.get();
    }

    /** @return true if a transaction is active on this thread */
    public boolean isActive() {
        return CURRENT.get() != null;
    }

    /** Starts a transaction on the current thread. */
    public void begin() {
        if (isActive()) throw new IllegalStateException("A transaction is already active");
        Connection c = DBConnection.getInstance().getConnection();
        try {
            c.setAutoCommit(false);
        } catch (SQLException e) {
            DatabaseUtils.closeQuietly(c);
            throw new DataAccessException("Cannot start transaction", e);
        }
        CURRENT.set(c);
    }

    /** Commits and ends the current transaction. */
    public void commit() {
        Connection c = CURRENT.get();
        if (c == null) throw new IllegalStateException("No active transaction");
        try {
            c.commit();
        } catch (SQLException e) {
            throw new DataAccessException("Commit failed", e);
        } finally {
            end(c);
        }
    }

    /** Rolls back and ends the current transaction (does nothing if none is active). */
    public void rollback() {
        Connection c = CURRENT.get();
        if (c == null) return;
        try {
            c.rollback();
        } catch (SQLException ignored) {
            // connection is discarded anyway
        } finally {
            end(c);
        }
    }

    private void end(Connection c) {
        CURRENT.remove();
        DatabaseUtils.closeQuietly(c);
    }

    /**
     * Runs the work in one transaction: commit on success, rollback on any exception.
     * If a transaction is already active the work simply joins it.
     *
     * @param work the unit of work
     * @return the result of the work
     */
    public <T> T execute(Callable<T> work) {
        if (isActive()) {
            return call(work);
        }
        begin();
        try {
            T result = call(work);
            commit();
            return result;
        } catch (RuntimeException e) {
            rollback();
            throw e;
        }
    }

    private static <T> T call(Callable<T> work) {
        try {
            return work.call();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new DataAccessException("Transaction failed: " + e.getMessage(), e);
        }
    }
}
