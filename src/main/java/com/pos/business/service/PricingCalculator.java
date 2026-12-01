package com.pos.business.service;

import com.pos.model.SaleItem;
import java.util.List;

/** Pure price arithmetic for a cart. All results are rounded to two decimals. */
public interface PricingCalculator {
    double subtotal(List<SaleItem> cart);

    /** @return the subtotal after subtracting the percentage discount */
    double applyDiscount(double subtotal, double percent);

    /** @return the money value of the discount */
    double discountAmount(double subtotal, double percent);

    double calculateTax(double amount, double rate);

    /** @return subtotal - discount + tax */
    double total(double subtotal, double discountPercent, double taxRate);
}
