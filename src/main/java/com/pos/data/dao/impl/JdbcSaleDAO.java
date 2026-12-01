package com.pos.data.dao.impl;

import com.pos.data.dao.SaleDAO;
import com.pos.model.Cashier;
import com.pos.model.Sale;
import com.pos.model.SaleItem;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** JDBC implementation of {@link SaleDAO}. A sale and its items are written in one transaction. */
public class JdbcSaleDAO extends BaseDAO implements SaleDAO {
    private static final String SELECT = "SELECT s.sale_id, s.branch_code, s.cashier_username, u.name AS cashier_name, "
            + "s.sale_date, s.subtotal, s.discount_percent, s.discount_amount, s.tax_amount, s.total_amount "
            + "FROM sale s JOIN app_user u ON u.username = s.cashier_username ";
    private static final int CHUNK = 500;

    private static Sale map(ResultSet rs) throws SQLException {
        Sale s = new Sale();
        s.setSaleId(rs.getString("sale_id"));
        s.setBranchCode(rs.getString("branch_code"));
        Cashier c = new Cashier();
        c.setUsername(rs.getString("cashier_username"));
        c.setName(rs.getString("cashier_name"));
        c.setBranchCode(s.getBranchCode());
        s.setCashier(c);
        s.setSaleDate(rs.getTimestamp("sale_date").toLocalDateTime());
        s.setSubtotal(rs.getDouble("subtotal"));
        s.setDiscountPercent(rs.getDouble("discount_percent"));
        s.setDiscountAmount(rs.getDouble("discount_amount"));
        s.setTaxAmount(rs.getDouble("tax_amount"));
        s.setTotalAmount(rs.getDouble("total_amount"));
        return s;
    }

    @Override
    public void save(Sale sale) {
        executeTransaction(() -> {
            executeUpdate("INSERT INTO sale (sale_id, branch_code, cashier_username, sale_date, subtotal, "
                            + "discount_percent, discount_amount, tax_amount, total_amount) VALUES (?,?,?,?,?,?,?,?,?)",
                    sale.getSaleId(), sale.getBranchCode(), sale.getCashier().getUsername(), sale.getSaleDate(),
                    sale.getSubtotal(), sale.getDiscountPercent(), sale.getDiscountAmount(), sale.getTaxAmount(),
                    sale.getTotalAmount());
            List<Object[]> rows = new ArrayList<>();
            for (SaleItem i : sale.getItems()) {
                rows.add(new Object[] {sale.getSaleId(), i.getProduct().getProductId(), i.getQuantity(), i.getUnitPrice()});
            }
            executeBatchUpdate("INSERT INTO sale_item (sale_id, product_id, quantity, unit_price) VALUES (?,?,?,?)", rows);
            return null;
        });
    }

    @Override
    public Sale findById(String id) {
        List<Sale> sales = executeQuery(SELECT + "WHERE s.sale_id = ?", JdbcSaleDAO::map, id);
        loadItems(sales);
        return sales.isEmpty() ? null : sales.get(0);
    }

    @Override
    public List<Sale> findAll() {
        List<Sale> sales = executeQuery(SELECT + "ORDER BY s.sale_date DESC", JdbcSaleDAO::map);
        loadItems(sales);
        return sales;
    }

    @Override
    public List<Sale> findByBranch(String branchCode) {
        List<Sale> sales = executeQuery(SELECT + "WHERE s.branch_code = ? ORDER BY s.sale_date DESC",
                JdbcSaleDAO::map, branchCode);
        loadItems(sales);
        return sales;
    }

    @Override
    public List<Sale> findBetween(String branchCode, LocalDate from, LocalDate to) {
        Object start = from.atStartOfDay();
        Object end = to.plusDays(1).atStartOfDay();
        List<Sale> sales = branchCode == null
                ? executeQuery(SELECT + "WHERE s.sale_date >= ? AND s.sale_date < ? ORDER BY s.sale_date DESC",
                        JdbcSaleDAO::map, start, end)
                : executeQuery(SELECT + "WHERE s.branch_code = ? AND s.sale_date >= ? AND s.sale_date < ? "
                        + "ORDER BY s.sale_date DESC", JdbcSaleDAO::map, branchCode, start, end);
        loadItems(sales);
        return sales;
    }

    private void loadItems(List<Sale> sales) {
        Map<String, Sale> byId = new HashMap<>();
        for (Sale s : sales) byId.put(s.getSaleId(), s);
        for (int from = 0; from < sales.size(); from += CHUNK) {
            List<Sale> chunk = sales.subList(from, Math.min(sales.size(), from + CHUNK));
            String marks = String.join(",", java.util.Collections.nCopies(chunk.size(), "?"));
            Object[] ids = chunk.stream().map(Sale::getSaleId).toArray();
            List<Object[]> rows = executeQuery("SELECT si.sale_id, si.quantity, si.unit_price, " + PRODUCT_COLUMNS
                    + " FROM sale_item si JOIN " + PRODUCT_JOIN + " ON p.product_id = si.product_id "
                    + "WHERE si.sale_id IN (" + marks + ")",
                    rs -> new Object[] {rs.getString("sale_id"),
                            new SaleItem(mapProduct(rs), rs.getInt("quantity"), rs.getDouble("unit_price"))}, ids);
            for (Object[] r : rows) byId.get((String) r[0]).getItems().add((SaleItem) r[1]);
        }
    }

    @Override
    public void update(Sale sale) {
        throw new UnsupportedOperationException("Completed sales cannot be modified");
    }

    @Override
    public void delete(String id) {
        executeUpdate("DELETE FROM sale WHERE sale_id = ?", id);
    }
}
