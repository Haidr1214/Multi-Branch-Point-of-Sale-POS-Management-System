package com.pos.data.dao.impl;

import com.pos.data.dao.VendorDAO;
import com.pos.model.Product;
import com.pos.model.Vendor;
import java.util.ArrayList;
import java.util.List;

/** JDBC twin of {@link HibernateVendorDAO}. */
public class JdbcVendorDAO extends BaseDAO implements VendorDAO {

    @Override
    public void save(Vendor v) {
        executeTransaction(() -> {
            executeUpdate("INSERT INTO vendor (vendor_id, name, contact_info) VALUES (?,?,?)",
                    v.getVendorId(), v.getName(), v.getContactInfo());
            writeLinks(v);
            return null;
        });
    }

    @Override
    public Vendor findById(String id) {
        Vendor v = queryOne("SELECT vendor_id, name, contact_info FROM vendor WHERE vendor_id = ?",
                rs -> new Vendor(rs.getString(1), rs.getString(2), rs.getString(3)), id);
        if (v != null) v.setProducts(loadProducts(id));
        return v;
    }

    @Override
    public List<Vendor> findAll() {
        List<Vendor> vendors = executeQuery("SELECT vendor_id, name, contact_info FROM vendor ORDER BY name",
                rs -> new Vendor(rs.getString(1), rs.getString(2), rs.getString(3)));
        for (Vendor v : vendors) v.setProducts(loadProducts(v.getVendorId()));
        return vendors;
    }

    private List<Product> loadProducts(String vendorId) {
        return new ArrayList<>(executeQuery("SELECT " + PRODUCT_COLUMNS + " FROM vendor_product vp JOIN "
                + PRODUCT_JOIN + " ON p.product_id = vp.product_id WHERE vp.vendor_id = ? ORDER BY p.name",
                BaseDAO::mapProduct, vendorId));
    }

    private void writeLinks(Vendor v) {
        List<Object[]> rows = new ArrayList<>();
        for (Product p : v.getProducts()) rows.add(new Object[] {v.getVendorId(), p.getProductId()});
        if (!rows.isEmpty()) {
            executeBatchUpdate("INSERT INTO vendor_product (vendor_id, product_id) VALUES (?,?)", rows);
        }
    }

    @Override
    public void update(Vendor v) {
        executeTransaction(() -> {
            executeUpdate("UPDATE vendor SET name = ?, contact_info = ? WHERE vendor_id = ?",
                    v.getName(), v.getContactInfo(), v.getVendorId());
            executeUpdate("DELETE FROM vendor_product WHERE vendor_id = ?", v.getVendorId());
            writeLinks(v);
            return null;
        });
    }

    @Override
    public void delete(String id) {
        executeUpdate("DELETE FROM vendor WHERE vendor_id = ?", id);
    }
}
