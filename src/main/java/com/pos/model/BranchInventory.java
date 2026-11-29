package com.pos.model;

import java.io.Serializable;

/** Stock quantity and low-stock threshold of one product in one branch (table {@code branch_inventory}). */
public class BranchInventory implements Serializable {
    private static final long serialVersionUID = 1L;

    private String branchCode;
    private Product product;
    private int quantity;
    private int lowStockThreshold;

    public BranchInventory() { }

    public BranchInventory(String branchCode, Product product, int quantity, int lowStockThreshold) {
        this.branchCode = branchCode;
        this.product = product;
        this.quantity = quantity;
        this.lowStockThreshold = lowStockThreshold;
    }

    /** @return true if at least one unit is available */
    public boolean isInStock() { return quantity > 0; }

    /** @return true if the quantity is at or below the threshold */
    public boolean isLowStock() { return quantity <= lowStockThreshold; }

    /** @return quantity multiplied by the original (cost) price */
    public double getStockValue() {
        return product == null ? 0 : quantity * product.getOriginalPrice();
    }

    public String getBranchCode() { return branchCode; }
    public void setBranchCode(String branchCode) { this.branchCode = branchCode; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public int getLowStockThreshold() { return lowStockThreshold; }
    public void setLowStockThreshold(int lowStockThreshold) { this.lowStockThreshold = lowStockThreshold; }
}
