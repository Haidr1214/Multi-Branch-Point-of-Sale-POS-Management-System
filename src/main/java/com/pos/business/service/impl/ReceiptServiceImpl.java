package com.pos.business.service.impl;

import com.pos.business.security.AppConfig;
import com.pos.business.service.ReceiptService;
import com.pos.model.Sale;
import com.pos.model.SaleItem;
import java.time.format.DateTimeFormatter;

/** Plain text receipt formatter. */
public class ReceiptServiceImpl implements ReceiptService {
    private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int WIDTH = 44;

    @Override
    public String generateReceipt(Sale s) {
        AppConfig cfg = AppConfig.getInstance();
        StringBuilder sb = new StringBuilder();
        line(sb, '=');
        sb.append(center("MULTI-BRANCH POS")).append('\n');
        sb.append(center("Branch " + s.getBranchCode())).append('\n');
        line(sb, '=');
        sb.append("Receipt : ").append(s.getSaleId()).append('\n');
        sb.append("Date    : ").append(s.getSaleDate().format(F)).append('\n');
        sb.append("Cashier : ").append(s.getCashier().getName() != null ? s.getCashier().getName() : s.getCashier().getUsername()).append('\n');
        line(sb, '-');
        sb.append(String.format("%-20s %4s %8s %9s%n", "Item", "Qty", "Price", "Total"));
        line(sb, '-');
        for (SaleItem i : s.getItems()) {
            String name = i.getProduct().getName();
            if (name.length() > 20) name = name.substring(0, 19) + ".";
            sb.append(String.format("%-20s %4d %8.2f %9.2f%n", name, i.getQuantity(), i.getUnitPrice(), i.getLineTotal()));
        }
        line(sb, '-');
        sb.append(String.format("%-30s %13s%n", "Subtotal", cfg.format(s.getSubtotal())));
        if (s.getDiscountAmount() > 0) {
            sb.append(String.format("%-30s %13s%n", "Discount (" + trim(s.getDiscountPercent()) + "%)",
                    "-" + cfg.format(s.getDiscountAmount())));
        }
        sb.append(String.format("%-30s %13s%n", "Tax", cfg.format(s.getTaxAmount())));
        line(sb, '=');
        sb.append(String.format("%-30s %13s%n", "TOTAL", cfg.format(s.getTotalAmount())));
        line(sb, '=');
        sb.append(center("Thank you for shopping with us!")).append('\n');
        return sb.toString();
    }

    private static String trim(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }

    private static void line(StringBuilder sb, char c) {
        sb.append(String.valueOf(c).repeat(WIDTH)).append('\n');
    }

    private static String center(String t) {
        int pad = Math.max(0, (WIDTH - t.length()) / 2);
        return " ".repeat(pad) + t;
    }
}
