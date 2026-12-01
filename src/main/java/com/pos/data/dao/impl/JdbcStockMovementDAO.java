package com.pos.data.dao.impl;

import com.pos.data.dao.StockMovementDAO;
import com.pos.model.MovementType;
import com.pos.model.StockMovement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** JDBC implementation of {@link StockMovementDAO}. */
public class JdbcStockMovementDAO extends BaseDAO implements StockMovementDAO {
    private static final String SELECT = "SELECT sm.movement_id, sm.branch_code, sm.type, sm.quantity_change, "
            + "sm.performed_by, sm.created_at, " + PRODUCT_COLUMNS
            + " FROM stock_movement sm JOIN " + PRODUCT_JOIN + " ON p.product_id = sm.product_id ";

    private static StockMovement map(ResultSet rs) throws SQLException {
        return new StockMovement(rs.getString("movement_id"), rs.getString("branch_code"), mapProduct(rs),
                MovementType.valueOf(rs.getString("type")), rs.getInt("quantity_change"),
                rs.getString("performed_by"), rs.getTimestamp("created_at").toLocalDateTime());
    }

    @Override
    public void save(StockMovement m) {
        executeUpdate("INSERT INTO stock_movement (movement_id, branch_code, product_id, type, quantity_change, "
                        + "performed_by, created_at) VALUES (?,?,?,?,?,?,?)",
                m.getMovementId(), m.getBranchCode(), m.getProduct().getProductId(), m.getType().name(),
                m.getQuantityChange(), m.getPerformedBy(), m.getTimestamp());
    }

    @Override
    public StockMovement findById(String id) {
        return queryOne(SELECT + "WHERE sm.movement_id = ?", JdbcStockMovementDAO::map, id);
    }

    @Override
    public List<StockMovement> findAll() {
        return executeQuery(SELECT + "ORDER BY sm.created_at DESC LIMIT 1000", JdbcStockMovementDAO::map);
    }

    @Override
    public List<StockMovement> findByBranch(String branchCode) {
        return executeQuery(SELECT + "WHERE sm.branch_code = ? ORDER BY sm.created_at DESC LIMIT 500",
                JdbcStockMovementDAO::map, branchCode);
    }

    @Override
    public void update(StockMovement entity) {
        throw new UnsupportedOperationException("Stock movements are an append-only audit log");
    }

    @Override
    public void delete(String id) {
        throw new UnsupportedOperationException("Stock movements are an append-only audit log");
    }
}
