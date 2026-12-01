package com.pos.business;

import static org.junit.jupiter.api.Assertions.*;

import com.pos.business.exception.ValidationException;
import com.pos.business.service.impl.DefaultPricingCalculator;
import com.pos.model.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class DefaultPricingCalculatorTest {
    private final DefaultPricingCalculator calc = new DefaultPricingCalculator();

    private SaleItem item(double price, int qty) {
        return new SaleItem(new Product("P", "x", new Category("c"), 0, price, price, price), qty, price);
    }

    @Test
    void subtotalSumsLines() {
        assertEquals(10.50, calc.subtotal(List.of(item(2.50, 2), item(5.50, 1))), 0.0001);
    }

    @Test
    void emptyCartHasZeroSubtotal() {
        assertEquals(0.0, calc.subtotal(List.of()), 0.0001);
    }

    @Test
    void discountIsPercentOfSubtotal() {
        assertEquals(10.0, calc.discountAmount(100, 10), 0.0001);
        assertEquals(90.0, calc.applyDiscount(100, 10), 0.0001);
    }

    @Test
    void taxIsRoundedHalfUpToCents() {
        assertEquals(0.01, calc.calculateTax(0.05, 0.10), 0.0001);   // 0.005 -> 0.01
        assertEquals(1.34, calc.calculateTax(13.35, 0.10), 0.0001);  // 1.335 -> 1.34
    }

    @Test
    void totalCombinesDiscountAndTax() {
        // 100 - 10% = 90, + 10% tax = 99
        assertEquals(99.0, calc.total(100, 10, 0.10), 0.0001);
    }

    @Test
    void noFloatingPointNoise() {
        assertEquals(0.3, calc.subtotal(List.of(item(0.1, 1), item(0.2, 1))), 0.0);
    }

    @Test
    void invalidDiscountIsRejected() {
        assertThrows(ValidationException.class, () -> calc.discountAmount(100, -1));
        assertThrows(ValidationException.class, () -> calc.discountAmount(100, 100.5));
    }

    @Test
    void negativeTaxRateIsRejected() {
        assertThrows(ValidationException.class, () -> calc.calculateTax(10, -0.1));
    }
}
