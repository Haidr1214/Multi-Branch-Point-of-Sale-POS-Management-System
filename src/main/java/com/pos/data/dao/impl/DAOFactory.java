package com.pos.data.dao.impl;

import com.pos.data.config.DBConnection;
import com.pos.data.config.HibernateUtil;
import com.pos.data.config.TransactionManager;
import com.pos.data.dao.*;

/**
 * Factory that creates DAO instances (Factory pattern). Users, sales, inventory and stock
 * movements always use JDBC. Branches, categories, products and vendors use Hibernate by
 * default; if Hibernate cannot start (for example a missing library) the factory logs a
 * warning and falls back to the equivalent JDBC DAOs, so the application keeps running.
 * Set {@code db.persistence=jdbc} in {@code database.properties} to force JDBC.
 */
public class DAOFactory {
    private static final DAOFactory INSTANCE = new DAOFactory();

    private volatile boolean useHibernate = true;
    private boolean initialised;

    private DAOFactory() { }

    /** @return the shared factory */
    public static DAOFactory getInstance() {
        return INSTANCE;
    }

    /** Decides between Hibernate and JDBC for the entity DAOs. Safe to call repeatedly. */
    public synchronized void initialize() {
        if (initialised) return;
        initialised = true;
        String mode = DBConnection.getInstance().getProperty("db.persistence", "hibernate");
        if ("jdbc".equalsIgnoreCase(mode)) {
            useHibernate = false;
            return;
        }
        if (!DBConnection.getInstance().testConnection()) {
            return; // database is down: keep Hibernate, it is built lazily on first use
        }
        try {
            HibernateUtil.getSessionFactory();
        } catch (Throwable t) {
            useHibernate = false;
            System.err.println("[POS] Hibernate could not start (" + t + "). Falling back to JDBC DAOs.");
        }
    }

    /** @return true if the entity DAOs are backed by Hibernate */
    public boolean isUsingHibernate() { return useHibernate; }

    public UserDAO getUserDAO() { return new JdbcUserDAO(); }
    public SaleDAO getSaleDAO() { return new JdbcSaleDAO(); }
    public InventoryDAO getInventoryDAO() { return new JdbcInventoryDAO(); }
    public StockMovementDAO getStockMovementDAO() { return new JdbcStockMovementDAO(); }
    public BranchDAO getBranchDAO() { return useHibernate ? new HibernateBranchDAO() : new JdbcBranchDAO(); }
    public CategoryDAO getCategoryDAO() { return useHibernate ? new HibernateCategoryDAO() : new JdbcCategoryDAO(); }
    public ProductDAO getProductDAO() { return useHibernate ? new HibernateProductDAO() : new JdbcProductDAO(); }
    public VendorDAO getVendorDAO() { return useHibernate ? new HibernateVendorDAO() : new JdbcVendorDAO(); }
    public TransactionManager getTransactionManager() { return new TransactionManager(); }
}
