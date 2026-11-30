package com.pos.business.service.impl;

import com.pos.business.event.EventPublisher;
import com.pos.business.event.LowStockEvent;
import com.pos.business.event.StockUpdatedEvent;
import com.pos.business.exception.AuthorizationException;
import com.pos.business.exception.ValidationException;
import com.pos.business.security.AppConfig;
import com.pos.business.security.PermissionService;
import com.pos.business.service.InventoryService;
import com.pos.business.service.PricingCalculator;
import com.pos.business.service.SaleService;
import com.pos.data.config.TransactionManager;
import com.pos.data.dao.SaleDAO;
import com.pos.model.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Default {@link SaleService}. {@link #checkout} validates the cart, saves the sale, deducts stock
 * and writes the stock audit rows in a single transaction; events are published after the commit.
 */
public class SaleServiceImpl extends AbstractService implements SaleService {
    private final SaleDAO saleDAO;
    private final InventoryService inventory;
    private final PricingCalculator pricing;
    private final TransactionManager tx;
    private final EventPublisher events;

    public SaleServiceImpl(SaleDAO saleDAO, InventoryService inventory, PricingCalculator pricing,
                           TransactionManager tx, EventPublisher events, PermissionService permissions) {
        super(permissions);
        this.saleDAO = saleDAO;
        this.inventory = inventory;
        this.pricing = pricing;
        this.tx = tx;
        this.events = events;
    }

    @Override
    public Sale checkout(List<SaleItem> cart, double discountPercent, Cashier cashier) {
        User actor = require(Permission.PROCESS_SALE);
        if (cashier == null || !actor.getUsername().equals(cashier.getUsername())) {
            throw new AuthorizationException("A sale must be processed by the logged-in cashier");
        }
        if (cart == null || cart.isEmpty()) throw new ValidationException("The cart is empty");

        // merge duplicate products and take the price from the product, not from the UI
        Map<String, SaleItem> lines = new LinkedHashMap<>();
        for (SaleItem in : cart) {
            if (in.getProduct() == null) throw new ValidationException("Cart contains an unknown product");
            if (in.getQuantity() <= 0) throw new ValidationException("Quantity must be at least 1 for " + in.getProduct().getName());
            lines.merge(in.getProduct().getProductId(),
                    new SaleItem(in.getProduct(), in.getQuantity(), in.getProduct().getSalePrice()),
                    (a, b) -> new SaleItem(a.getProduct(), a.getQuantity() + b.getQuantity(), a.getUnitPrice()));
        }
        List<SaleItem> items = new ArrayList<>(lines.values());

        double taxRate = AppConfig.getInstance().getTaxRate();
        Sale sale = new Sale();
        sale.setSaleId(IdGenerator.next("S"));
        sale.setBranchCode(actor.getBranchCode());
        sale.setCashier(cashier);
        sale.setSaleDate(LocalDateTime.now().withNano(0));
        sale.setItems(items);
        double subtotal = pricing.subtotal(items);
        sale.setSubtotal(subtotal);
        sale.setDiscountPercent(discountPercent);
        sale.setDiscountAmount(pricing.discountAmount(subtotal, discountPercent));
        double discounted = pricing.applyDiscount(subtotal, discountPercent);
        sale.setTaxAmount(pricing.calculateTax(discounted, taxRate));
        sale.setTotalAmount(pricing.total(subtotal, discountPercent, taxRate));

        guardRun(() -> tx.execute(() -> {
            saleDAO.save(sale);
            inventory.deductStockForSale(sale);
            return null;
        }));

        events.publish(new StockUpdatedEvent(sale.getBranchCode()));
        Set<String> sold = new HashSet<>();
        items.forEach(i -> sold.add(i.getProduct().getProductId()));
        List<BranchInventory> low = inventory.getLowStock(sale.getBranchCode()).stream()
                .filter(i -> sold.contains(i.getProduct().getProductId())).toList();
        if (!low.isEmpty()) events.publish(new LowStockEvent(low));
        return sale;
    }

    @Override
    public List<Sale> getSalesByBranch(String code) {
        requireAny(Permission.PROCESS_SALE, Permission.VIEW_BRANCH_REPORTS, Permission.VIEW_ALL_REPORTS);
        requireBranchAccess(code);
        return guard(() -> saleDAO.findByBranch(code));
    }

    @Override
    public List<Sale> getSalesBetween(String code, LocalDate from, LocalDate to) {
        requireAny(Permission.PROCESS_SALE, Permission.VIEW_BRANCH_REPORTS, Permission.VIEW_ALL_REPORTS);
        requireBranchAccess(code);
        if (from == null || to == null || to.isBefore(from)) throw new ValidationException("Choose a valid date range");
        return guard(() -> saleDAO.findBetween(code, from, to));
    }
}
