package com.pos.model;

import java.io.Serializable;

/** One line of a {@link Sale}: a product, a quantity and the unit price charged. */
public class SaleItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private Product product;
    private int quantity;
    private double unitPrice;

    public SaleItem() { }

    public SaleItem(Product product, int quantity, double unitPrice) {
        this.product = product;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    /** @return unit price multiplied by quantity */
    public double getLineTotal() { return unitPrice * quantity; }

    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }
}
