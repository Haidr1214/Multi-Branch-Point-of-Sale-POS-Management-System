package com.pos.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * A product created while the database was unreachable. It waits in the offline
 * store together with the branch and opening stock until it can be synchronized.
 */
public class PendingProduct implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Product product;
    private final String branchCode;
    private final int initialQuantity;
    private final LocalDateTime savedAt = LocalDateTime.now();

    public PendingProduct(Product product, String branchCode, int initialQuantity) {
        this.product = product;
        this.branchCode = branchCode;
        this.initialQuantity = initialQuantity;
    }

    public Product getProduct() { return product; }
    public String getBranchCode() { return branchCode; }
    public int getInitialQuantity() { return initialQuantity; }
    public LocalDateTime getSavedAt() { return savedAt; }
}
