package com.pos.business.service;

import com.pos.model.Cashier;
import com.pos.model.Sale;
import com.pos.model.SaleItem;
import java.time.LocalDate;
import java.util.List;

/** Sales processing and sales queries. */
public interface SaleService {
    /**
     * Completes a sale: validates stock, saves the sale, deducts stock and publishes events,
     * all in one transaction.
     *
     * @throws com.pos.business.exception.InsufficientStockException if any line exceeds the available stock
     */
    Sale checkout(List<SaleItem> cart, double discountPercent, Cashier c);

    List<Sale> getSalesByBranch(String code);
    List<Sale> getSalesBetween(String code, LocalDate from, LocalDate to);
}
