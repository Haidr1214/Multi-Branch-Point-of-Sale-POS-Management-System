package com.pos.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** A completed sale made of one or more {@link SaleItem}s (table {@code sale}). */
public class Sale implements Serializable {
    private static final long serialVersionUID = 1L;

    private String saleId;
    private String branchCode;
    private Cashier cashier;
    private LocalDateTime saleDate;
    private List<SaleItem> items = new ArrayList<>();
    private double subtotal;
    private double discountPercent;
    private double discountAmount;
    private double taxAmount;
    private double totalAmount;

    /** @return total number of units across all lines */
    public int getTotalQuantity() { return items.stream().mapToInt(SaleItem::getQuantity).sum(); }

    /** @return number of distinct lines */
    public int getItemCount() { return items.size(); }

    public String getSaleId() { return saleId; }
    public void setSaleId(String saleId) { this.saleId = saleId; }
    public String getBranchCode() { return branchCode; }
    public void setBranchCode(String branchCode) { this.branchCode = branchCode; }
    public Cashier getCashier() { return cashier; }
    public void setCashier(Cashier cashier) { this.cashier = cashier; }
    public LocalDateTime getSaleDate() { return saleDate; }
    public void setSaleDate(LocalDateTime saleDate) { this.saleDate = saleDate; }
    public List<SaleItem> getItems() { return items; }
    public void setItems(List<SaleItem> items) { this.items = items; }
    public double getSubtotal() { return subtotal; }
    public void setSubtotal(double subtotal) { this.subtotal = subtotal; }
    public double getDiscountPercent() { return discountPercent; }
    public void setDiscountPercent(double discountPercent) { this.discountPercent = discountPercent; }
    public double getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(double discountAmount) { this.discountAmount = discountAmount; }
    public double getTaxAmount() { return taxAmount; }
    public void setTaxAmount(double taxAmount) { this.taxAmount = taxAmount; }
    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
}
