package com.pos.model;

import java.io.Serializable;

/** Application settings that can be saved to and restored from a serialized snapshot file. */
public class AppSettings implements Serializable {
    private static final long serialVersionUID = 1L;

    private int lowStockThreshold = 10;
    private double taxRate = 0.10;
    private String currencySymbol = "$";

    public AppSettings() { }

    public AppSettings(int lowStockThreshold, double taxRate, String currencySymbol) {
        this.lowStockThreshold = lowStockThreshold;
        this.taxRate = taxRate;
        this.currencySymbol = currencySymbol;
    }

    public int getLowStockThreshold() { return lowStockThreshold; }
    public void setLowStockThreshold(int lowStockThreshold) { this.lowStockThreshold = lowStockThreshold; }
    public double getTaxRate() { return taxRate; }
    public void setTaxRate(double taxRate) { this.taxRate = taxRate; }
    public String getCurrencySymbol() { return currencySymbol; }
    public void setCurrencySymbol(String currencySymbol) { this.currencySymbol = currencySymbol; }
}
