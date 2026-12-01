package com.pos.business.factory;

import com.pos.business.event.EventPublisher;
import com.pos.business.security.PasswordHasher;
import com.pos.business.security.PermissionService;
import com.pos.business.security.RoleBasedPermissionService;
import com.pos.business.security.SessionManager;
import com.pos.business.service.*;
import com.pos.business.service.impl.*;
import com.pos.data.config.DBConnection;
import com.pos.data.config.DatabaseInitializer;
import com.pos.data.config.HibernateUtil;
import com.pos.data.config.TransactionManager;
import com.pos.data.dao.DataAccessException;
import com.pos.data.dao.impl.DAOFactory;
import com.pos.data.offline.ConnectivityChecker;
import com.pos.data.offline.OfflineStore;

/**
 * Factory and composition root of the business layer (Factory pattern). It is the only place that
 * knows which concrete DAO and service classes exist, so the presentation layer only ever sees
 * service interfaces and never touches the data layer.
 */
public final class ServiceFactory {
    private static final ServiceFactory INSTANCE = new ServiceFactory();

    /** Result of {@link #bootstrap()}. */
    public record BootstrapResult(boolean databaseOnline, String message) { }

    private final EventPublisher events = new EventPublisher();
    private final PermissionService permissions = new RoleBasedPermissionService();
    private final PasswordHasher hasher = new PasswordHasher();
    private final PricingCalculator pricing = new DefaultPricingCalculator();
    private final ReceiptService receipts = new ReceiptServiceImpl();
    private final TransactionManager tx = new TransactionManager();
    private final OfflineStore offlineStore = new OfflineStore();
    private final ConnectivityService connectivity = new ConnectivityServiceImpl(new ConnectivityChecker());

    private AuthService auth;
    private BranchService branches;
    private UserService users;
    private ProductService products;
    private InventoryService inventory;
    private VendorService vendors;
    private SaleService sales;
    private ReportService reports;
    private SnapshotService snapshots;
    private SyncService sync;

    private ServiceFactory() { }

    /** @return the shared factory */
    public static ServiceFactory getInstance() { return INSTANCE; }

    /**
     * Prepares persistence: creates the schema on first run and chooses Hibernate or JDBC.
     * Never throws; a missing database is reported in the result so the UI can show it.
     */
    public synchronized BootstrapResult bootstrap() {
        try {
            boolean created = DatabaseInitializer.ensureSchema();
            DAOFactory.getInstance().initialize();
            return new BootstrapResult(true, created ? "Database created with demo data" : "Database connected");
        } catch (DataAccessException e) {
            DAOFactory.getInstance().initialize();
            return new BootstrapResult(false, e.getMessage());
        }
    }

    /** Releases the Hibernate session factory and the database connection holder. */
    public void shutdown() {
        try {
            HibernateUtil.shutdown();
        } catch (Throwable ignored) {
            // Hibernate may be absent or never started
        }
        DBConnection.getInstance().closeConnection();
    }

    public EventPublisher getEventPublisher() { return events; }
    public PermissionService getPermissionService() { return permissions; }
    public PricingCalculator getPricingCalculator() { return pricing; }
    public ReceiptService getReceiptService() { return receipts; }
    public ConnectivityService getConnectivityService() { return connectivity; }

    public synchronized AuthService getAuthService() {
        if (auth == null) {
            DAOFactory d = DAOFactory.getInstance();
            auth = new AuthServiceImpl(d.getUserDAO(), d.getBranchDAO(), hasher, SessionManager.getInstance(), permissions);
        }
        return auth;
    }

    public synchronized BranchService getBranchService() {
        if (branches == null) {
            DAOFactory d = DAOFactory.getInstance();
            branches = new BranchServiceImpl(d.getBranchDAO(), d.getUserDAO(), permissions);
        }
        return branches;
    }

    public synchronized UserService getUserService() {
        if (users == null) {
            DAOFactory d = DAOFactory.getInstance();
            users = new UserServiceImpl(d.getUserDAO(), d.getBranchDAO(), hasher, permissions);
        }
        return users;
    }

    public synchronized InventoryService getInventoryService() {
        if (inventory == null) {
            DAOFactory d = DAOFactory.getInstance();
            inventory = new InventoryServiceImpl(d.getInventoryDAO(), d.getStockMovementDAO(), tx, events, permissions);
        }
        return inventory;
    }

    public synchronized ProductService getProductService() {
        if (products == null) {
            DAOFactory d = DAOFactory.getInstance();
            products = new ProductServiceImpl(d.getProductDAO(), d.getCategoryDAO(), getInventoryService(), permissions);
        }
        return products;
    }

    public synchronized VendorService getVendorService() {
        if (vendors == null) {
            DAOFactory d = DAOFactory.getInstance();
            vendors = new VendorServiceImpl(d.getVendorDAO(), d.getProductDAO(), permissions);
        }
        return vendors;
    }

    public synchronized SaleService getSaleService() {
        if (sales == null) {
            DAOFactory d = DAOFactory.getInstance();
            sales = new SaleServiceImpl(d.getSaleDAO(), getInventoryService(), pricing, tx, events, permissions);
        }
        return sales;
    }

    public synchronized ReportService getReportService() {
        if (reports == null) {
            DAOFactory d = DAOFactory.getInstance();
            reports = new ReportServiceImpl(d.getSaleDAO(), d.getInventoryDAO(), permissions);
        }
        return reports;
    }

    public synchronized SnapshotService getSnapshotService() {
        if (snapshots == null) snapshots = new SnapshotServiceImpl(permissions);
        return snapshots;
    }

    public synchronized SyncService getSyncService() {
        if (sync == null) {
            DAOFactory d = DAOFactory.getInstance();
            sync = new SyncServiceImpl(offlineStore, d.getProductDAO(), d.getCategoryDAO(), d.getInventoryDAO(),
                    d.getStockMovementDAO(), connectivity, events, permissions);
        }
        return sync;
    }
}
