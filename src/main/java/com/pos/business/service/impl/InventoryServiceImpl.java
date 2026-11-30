package com.pos.business.service.impl;

import com.pos.business.event.EventPublisher;
import com.pos.business.event.LowStockEvent;
import com.pos.business.event.StockUpdatedEvent;
import com.pos.business.exception.InsufficientStockException;
import com.pos.business.exception.ValidationException;
import com.pos.business.security.AppConfig;
import com.pos.business.security.PermissionService;
import com.pos.business.service.InventoryService;
import com.pos.data.config.TransactionManager;
import com.pos.data.dao.InventoryDAO;
import com.pos.data.dao.StockMovementDAO;
import com.pos.model.*;
import java.time.LocalDateTime;
import java.util.List;

/** Default {@link InventoryService}. */
public class InventoryServiceImpl extends AbstractService implements InventoryService {
    private final InventoryDAO inventoryDAO;
    private final StockMovementDAO movementDAO;
    private final TransactionManager tx;
    private final EventPublisher events;

    public InventoryServiceImpl(InventoryDAO inventoryDAO, StockMovementDAO movementDAO, TransactionManager tx,
                                EventPublisher events, PermissionService permissions) {
        super(permissions);
        this.inventoryDAO = inventoryDAO;
        this.movementDAO = movementDAO;
        this.tx = tx;
        this.events = events;
    }

    @Override
    public int getStock(String branch, String productId) {
        currentUser();
        requireBranchAccess(branch);
        return guard(() -> inventoryDAO.getQuantity(branch, productId));
    }

    @Override
    public void adjustStock(String branch, String productId, int delta, MovementType type) {
        User user = require(Permission.MANAGE_PRODUCTS);
        requireBranchAccess(branch);
        if (type == null || type == MovementType.SALE) {
            throw new ValidationException("Use RESTOCK or ADJUSTMENT for manual stock changes");
        }
        if (delta == 0) throw new ValidationException("Quantity change cannot be zero");
        if (type == MovementType.RESTOCK && delta < 0) throw new ValidationException("A restock must be a positive quantity");
        guardRun(() -> tx.execute(() -> {
            if (!inventoryDAO.adjustQuantity(branch, productId, delta, AppConfig.getInstance().getLowStockThreshold())) {
                throw new ValidationException("Stock cannot go below zero (available: "
                        + inventoryDAO.getQuantity(branch, productId) + ")");
            }
            Product p = new Product();
            p.setProductId(productId);
            movementDAO.save(new StockMovement(IdGenerator.next("M"), branch, p, type, delta,
                    user.getUsername(), LocalDateTime.now()));
            return null;
        }));
        events.publish(new StockUpdatedEvent(branch));
        List<BranchInventory> low = getLowStock(branch).stream()
                .filter(i -> i.getProduct().getProductId().equals(productId)).toList();
        if (delta < 0 && !low.isEmpty()) events.publish(new LowStockEvent(low));
    }

    @Override
    public void deductStockForSale(Sale s) {
        requireAny(Permission.PROCESS_SALE);
        for (SaleItem item : s.getItems()) {
            boolean ok = inventoryDAO.adjustQuantity(s.getBranchCode(), item.getProduct().getProductId(),
                    -item.getQuantity(), AppConfig.getInstance().getLowStockThreshold());
            if (!ok) {
                throw new InsufficientStockException("Not enough stock for " + item.getProduct().getName()
                        + " (available: " + inventoryDAO.getQuantity(s.getBranchCode(), item.getProduct().getProductId())
                        + ", requested: " + item.getQuantity() + ")");
            }
            movementDAO.save(new StockMovement(IdGenerator.next("M"), s.getBranchCode(), item.getProduct(),
                    MovementType.SALE, -item.getQuantity(), s.getCashier().getUsername(), s.getSaleDate()));
        }
    }

    @Override
    public List<BranchInventory> getInventory(String branch) {
        currentUser();
        requireBranchAccess(branch);
        return guard(() -> inventoryDAO.findByBranch(branch));
    }

    @Override
    public List<BranchInventory> getLowStock(String branch) {
        currentUser();
        requireBranchAccess(branch);
        return guard(() -> inventoryDAO.findLowStock(branch));
    }

    @Override
    public List<StockMovement> getMovements(String branch) {
        currentUser();
        requireBranchAccess(branch);
        return guard(() -> movementDAO.findByBranch(branch));
    }
}
