package com.pos.business.service;

import com.pos.model.BranchInventory;
import com.pos.model.MovementType;
import com.pos.model.Sale;
import com.pos.model.StockMovement;
import java.util.List;

/** Stock levels per branch and the audit log of stock changes. */
public interface InventoryService {
    int getStock(String branch, String productId);

    /**
     * Changes stock by {@code delta} (RESTOCK or ADJUSTMENT) and logs the movement.
     *
     * @throws com.pos.business.exception.ValidationException if stock would become negative
     */
    void adjustStock(String branch, String productId, int delta, MovementType type);

    /** Deducts the sold quantities and logs SALE movements. Runs inside the checkout transaction. */
    void deductStockForSale(Sale s);

    List<BranchInventory> getInventory(String branch);
    List<BranchInventory> getLowStock(String branch);
    List<StockMovement> getMovements(String branch);
}
