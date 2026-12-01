package com.pos.business.security;

import com.pos.model.AppSettings;

/** Singleton with the runtime settings (tax rate, low-stock threshold, currency symbol). */
public final class AppConfig {
    private static final AppConfig INSTANCE = new AppConfig();

    private double taxRate = 0.10;
    private int lowStockThreshold = 10;
    private String currencySymbol = "$";

    private AppConfig() { }

    /** @return the shared instance */
    public static AppConfig getInstance() { return INSTANCE; }

    public synchronized double getTaxRate() { return taxRate; }
    public synchronized int getLowStockThreshold() { return lowStockThreshold; }
    public synchronized String getCurrencySymbol() { return currencySymbol; }

    /** Applies restored or edited settings. */
    public synchronized void apply(AppSettings s) {
        this.taxRate = s.getTaxRate();
        this.lowStockThreshold = s.getLowStockThreshold();
        this.currencySymbol = s.getCurrencySymbol();
    }

    /** @return a serializable copy of the current settings */
    public synchronized AppSettings toSettings() {
        return new AppSettings(lowStockThreshold, taxRate, currencySymbol);
    }

    /** Restores the built-in defaults. */
    public synchronized void reset() {
        apply(new AppSettings());
    }

    /** @return the money amount with the currency symbol, e.g. {@code $12.50} */
    public String format(double amount) {
        return getCurrencySymbol() + String.format("%.2f", amount);
    }
}
