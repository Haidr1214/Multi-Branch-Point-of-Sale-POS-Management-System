package com.pos.data.dao;

import com.pos.model.StockMovement;
import java.util.List;

/** Persistence operations for the stock audit log. */
public interface StockMovementDAO extends GenericDAO<StockMovement, String> {
    List<StockMovement> findByBranch(String branchCode);
}
