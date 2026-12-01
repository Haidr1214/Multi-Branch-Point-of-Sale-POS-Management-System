package com.pos.data.dao.impl;

import com.pos.data.dao.InventoryDAO;
import com.pos.model.BranchInventory;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** JDBC implementation of {@link InventoryDAO}. */
public class JdbcInventoryDAO extends BaseDAO implements InventoryDAO {
    private static final String SELECT = "SELECT bi.branch_code, bi.quantity, bi.low_stock_threshold, "
            + PRODUCT_COLUMNS + " FROM branch_inventory bi JOIN " + PRODUCT_JOIN
            + " ON p.product_id = bi.product_id ";

    private static BranchInventory map(ResultSet rs) throws SQLException {
        return new BranchInventory(rs.getString("branch_code"), mapProduct(rs),
                rs.getInt("quantity"), rs.getInt("low_stock_threshold"));
    }

    @Override
    public void save(BranchInventory bi) {
        executeUpdate("INSERT INTO branch_inventory (branch_code, product_id, quantity, low_stock_threshold) "
                        + "VALUES (?,?,?,?) ON DUPLICATE KEY UPDATE quantity = VALUES(quantity), "
                        + "low_stock_threshold = VALUES(low_stock_threshold)",
                bi.getBranchCode(), bi.getProduct().getProductId(), bi.getQuantity(), bi.getLowStockThreshold());
    }

    @Override
    public BranchInventory findById(Key key) {
        return queryOne(SELECT + "WHERE bi.branch_code = ? AND bi.product_id = ?",
                JdbcInventoryDAO::map, key.branchCode(), key.productId());
    }

    @Override
    public List<BranchInventory> findAll() {
        return executeQuery(SELECT + "ORDER BY bi.branch_code, p.name", JdbcInventoryDAO::map);
    }

    @Override
    public List<BranchInventory> findByBranch(String branchCode) {
        return executeQuery(SELECT + "WHERE bi.branch_code = ? ORDER BY p.name", JdbcInventoryDAO::map, branchCode);
    }

    @Override
    public List<BranchInventory> findLowStock(String branchCode) {
        return executeQuery(SELECT + "WHERE bi.branch_code = ? AND bi.quantity <= bi.low_stock_threshold "
                + "ORDER BY bi.quantity, p.name", JdbcInventoryDAO::map, branchCode);
    }

    @Override
    public int getQuantity(String branchCode, String productId) {
        Integer q = queryOne("SELECT quantity FROM branch_inventory WHERE branch_code = ? AND product_id = ?",
                rs -> rs.getInt(1), branchCode, productId);
        return q == null ? 0 : q;
    }

    @Override
    public boolean adjustQuantity(String branchCode, String productId, int delta, int defaultThreshold) {
        if (delta == 0) return true;
        if (delta > 0) {
            executeUpdate("INSERT INTO branch_inventory (branch_code, product_id, quantity, low_stock_threshold) "
                            + "VALUES (?,?,?,?) ON DUPLICATE KEY UPDATE quantity = quantity + VALUES(quantity)",
                    branchCode, productId, delta, defaultThreshold);
            return true;
        }
        return executeUpdate("UPDATE branch_inventory SET quantity = quantity + ? "
                        + "WHERE branch_code = ? AND product_id = ? AND quantity + ? >= 0",
                delta, branchCode, productId, delta) > 0;
    }

    @Override
    public void update(BranchInventory bi) {
        executeUpdate("UPDATE branch_inventory SET quantity = ?, low_stock_threshold = ? "
                        + "WHERE branch_code = ? AND product_id = ?",
                bi.getQuantity(), bi.getLowStockThreshold(), bi.getBranchCode(), bi.getProduct().getProductId());
    }

    @Override
    public void delete(Key key) {
        executeUpdate("DELETE FROM branch_inventory WHERE branch_code = ? AND product_id = ?",
                key.branchCode(), key.productId());
    }
}
