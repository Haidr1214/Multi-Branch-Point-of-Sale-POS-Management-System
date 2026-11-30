package com.pos.business.service.impl;

import com.pos.business.exception.ValidationException;
import com.pos.business.service.PricingCalculator;
import com.pos.model.SaleItem;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** {@link PricingCalculator} that computes with {@link BigDecimal} and rounds half-up to cents. */
public class DefaultPricingCalculator implements PricingCalculator {

    private static BigDecimal bd(double v) {
        return BigDecimal.valueOf(v);
    }

    private static double round(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static void checkPercent(double percent) {
        if (percent < 0 || percent > 100 || Double.isNaN(percent)) {
            throw new ValidationException("Discount must be between 0 and 100 percent");
        }
    }

    @Override
    public double subtotal(List<SaleItem> cart) {
        BigDecimal sum = BigDecimal.ZERO;
        for (SaleItem i : cart) {
            sum = sum.add(bd(i.getUnitPrice()).multiply(BigDecimal.valueOf(i.getQuantity())));
        }
        return round(sum);
    }

    @Override
    public double discountAmount(double subtotal, double percent) {
        checkPercent(percent);
        return round(bd(subtotal).multiply(bd(percent)).divide(BigDecimal.valueOf(100)));
    }

    @Override
    public double applyDiscount(double subtotal, double percent) {
        return round(bd(subtotal).subtract(bd(discountAmount(subtotal, percent))));
    }

    @Override
    public double calculateTax(double amount, double rate) {
        if (rate < 0) throw new ValidationException("Tax rate cannot be negative");
        return round(bd(amount).multiply(bd(rate)));
    }

    @Override
    public double total(double subtotal, double discountPercent, double taxRate) {
        double discounted = applyDiscount(subtotal, discountPercent);
        return round(bd(discounted).add(bd(calculateTax(discounted, taxRate))));
    }
}
