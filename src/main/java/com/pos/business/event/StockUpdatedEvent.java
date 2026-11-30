package com.pos.business.event;

/** Stock of a branch changed (sale, restock or adjustment). The payload is the branch code. */
public class StockUpdatedEvent extends DataChangeEvent {
    public static final String TYPE = "STOCK_UPDATED";

    public StockUpdatedEvent(String branchCode) {
        super(TYPE, branchCode);
    }

    public String getBranchCode() { return (String) getPayload(); }
}
