package com.pos.business.event;

import com.pos.model.BranchInventory;
import java.util.List;

/** One or more products dropped to or below their low-stock threshold. */
public class LowStockEvent extends DataChangeEvent {
    public static final String TYPE = "LOW_STOCK";

    public LowStockEvent(List<BranchInventory> items) {
        super(TYPE, items);
    }

    @SuppressWarnings("unchecked")
    public List<BranchInventory> getItems() { return (List<BranchInventory>) getPayload(); }
}
