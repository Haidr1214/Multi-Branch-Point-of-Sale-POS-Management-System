package com.pos.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Audit record of one stock change (restock, sale or adjustment). */
public class StockMovement implements Serializable {
    private static final long serialVersionUID = 1L;

    private String movementId;
    private String branchCode;
    private Product product;
    private MovementType type;
    private int quantityChange;
    private String performedBy;
    private LocalDateTime timestamp;

    public StockMovement() { }

    public StockMovement(String movementId, String branchCode, Product product, MovementType type,
                         int quantityChange, String performedBy, LocalDateTime timestamp) {
        this.movementId = movementId;
        this.branchCode = branchCode;
        this.product = product;
        this.type = type;
        this.quantityChange = quantityChange;
        this.performedBy = performedBy;
        this.timestamp = timestamp;
    }

    public String getMovementId() { return movementId; }
    public String getBranchCode() { return branchCode; }
    public Product getProduct() { return product; }
    public MovementType getType() { return type; }
    public int getQuantityChange() { return quantityChange; }
    public String getPerformedBy() { return performedBy; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
