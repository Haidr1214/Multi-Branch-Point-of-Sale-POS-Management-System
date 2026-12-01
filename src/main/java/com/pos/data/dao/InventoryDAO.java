package com.pos.data.dao;

import com.pos.model.BranchInventory;
import java.util.List;

/** Persistence operations for per-branch stock levels (table {@code branch_inventory}). */
public interface InventoryDAO extends GenericDAO<BranchInventory, InventoryDAO.Key> {

    /** Composite primary key of an inventory row. */
    record Key(String branchCode, String productId) { }

    List<BranchInventory> findByBranch(String branchCode);
    List<BranchInventory> findLowStock(String branchCode);
    int getQuantity(String branchCode, String productId);

    /**
     * Atomically changes a stock quantity by {@code delta}. A negative delta only succeeds
     * if enough stock is available; a positive delta creates the row when needed.
     *
     * @param defaultThreshold low-stock threshold used if a new row is created
     * @return true if the change was applied, false if stock was insufficient
     */
    boolean adjustQuantity(String branchCode, String productId, int delta, int defaultThreshold);
}
