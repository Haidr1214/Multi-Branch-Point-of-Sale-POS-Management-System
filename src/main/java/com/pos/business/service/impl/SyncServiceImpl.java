package com.pos.business.service.impl;

import com.pos.business.event.EventPublisher;
import com.pos.business.event.SyncStatusChangedEvent;
import com.pos.business.exception.DatabaseUnavailableException;
import com.pos.business.exception.ValidationException;
import com.pos.business.security.AppConfig;
import com.pos.business.security.PermissionService;
import com.pos.business.service.ConnectivityService;
import com.pos.business.service.SyncService;
import com.pos.data.dao.*;
import com.pos.data.offline.OfflineStore;
import com.pos.model.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Default {@link SyncService}: file-backed queue plus duplicate-safe upload. */
public class SyncServiceImpl extends AbstractService implements SyncService {
    private final OfflineStore store;
    private final ProductDAO productDAO;
    private final CategoryDAO categoryDAO;
    private final InventoryDAO inventoryDAO;
    private final StockMovementDAO movementDAO;
    private final ConnectivityService connectivity;
    private final EventPublisher events;

    public SyncServiceImpl(OfflineStore store, ProductDAO productDAO, CategoryDAO categoryDAO,
                           InventoryDAO inventoryDAO, StockMovementDAO movementDAO,
                           ConnectivityService connectivity, EventPublisher events, PermissionService permissions) {
        super(permissions);
        this.store = store;
        this.productDAO = productDAO;
        this.categoryDAO = categoryDAO;
        this.inventoryDAO = inventoryDAO;
        this.movementDAO = movementDAO;
        this.connectivity = connectivity;
        this.events = events;
    }

    @Override
    public void saveOffline(PendingProduct p) {
        require(Permission.MANAGE_PRODUCTS);
        if (p == null || p.getProduct() == null) throw new ValidationException("Nothing to save");
        store.append(p);
        events.publish(new SyncStatusChangedEvent(store.size()));
    }

    @Override
    public boolean hasPendingData() {
        return store.size() > 0;
    }

    @Override
    public int pendingCount() {
        return store.size();
    }

    @Override
    public int syncPending() {
        User user = require(Permission.MANAGE_PRODUCTS);
        List<PendingProduct> queue = store.readAll();
        if (queue.isEmpty()) return 0;
        if (!connectivity.isDatabaseReachable()) {
            throw new DatabaseUnavailableException("The database is still unreachable. Your offline data is safe.");
        }
        int inserted = 0;
        List<PendingProduct> failed = new ArrayList<>();
        for (PendingProduct pp : queue) {
            try {
                if (upload(pp, user)) inserted++;
            } catch (RuntimeException e) {
                failed.add(pp);
                if (e instanceof DataAccessException dae && dae.isConnectivityFailure()) {
                    // connection dropped again: keep everything not yet processed
                    int idx = queue.indexOf(pp);
                    failed.addAll(queue.subList(idx + 1, queue.size()));
                    break;
                }
            }
        }
        store.writeAll(failed);
        events.publish(new SyncStatusChangedEvent(failed.size()));
        if (!failed.isEmpty() && inserted == 0) {
            throw new ValidationException(failed.size() + " record(s) could not be uploaded and remain queued");
        }
        return inserted;
    }

    /** @return true if inserted, false if the product already existed (skipped as duplicate) */
    private boolean upload(PendingProduct pp, User user) {
        Product p = pp.getProduct();
        if (productDAO.findById(p.getProductId()) != null) return false;
        Category c = p.getCategory() == null ? null : categoryDAO.findById(p.getCategory().getCategoryId());
        if (c == null && p.getCategory() != null) c = categoryDAO.findByName(p.getCategory().getName());
        if (c == null && p.getCategory() != null) {
            c = new Category(p.getCategory().getName());
            categoryDAO.save(c);
        }
        p.setCategory(c);
        productDAO.save(p);
        try {
            if (pp.getInitialQuantity() > 0) {
                inventoryDAO.adjustQuantity(pp.getBranchCode(), p.getProductId(), pp.getInitialQuantity(),
                        AppConfig.getInstance().getLowStockThreshold());
                movementDAO.save(new StockMovement(IdGenerator.next("M"), pp.getBranchCode(), p, MovementType.RESTOCK,
                        pp.getInitialQuantity(), user.getUsername(), LocalDateTime.now()));
            }
        } catch (RuntimeException e) {
            try { productDAO.delete(p.getProductId()); } catch (RuntimeException ignored) { /* best effort rollback */ }
            throw e;
        }
        return true;
    }
}
