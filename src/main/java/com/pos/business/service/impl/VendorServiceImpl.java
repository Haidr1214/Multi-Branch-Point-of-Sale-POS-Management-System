package com.pos.business.service.impl;

import com.pos.business.exception.ValidationException;
import com.pos.business.security.PermissionService;
import com.pos.business.service.VendorService;
import com.pos.data.dao.ProductDAO;
import com.pos.data.dao.VendorDAO;
import com.pos.model.Permission;
import com.pos.model.Product;
import com.pos.model.Vendor;
import java.util.ArrayList;
import java.util.List;

/** Default {@link VendorService}. */
public class VendorServiceImpl extends AbstractService implements VendorService {
    private final VendorDAO vendorDAO;
    private final ProductDAO productDAO;

    public VendorServiceImpl(VendorDAO vendorDAO, ProductDAO productDAO, PermissionService permissions) {
        super(permissions);
        this.vendorDAO = vendorDAO;
        this.productDAO = productDAO;
    }

    private void validate(Vendor v) {
        String id = requireText(v.getVendorId(), "Vendor ID");
        if (!id.matches("[A-Za-z0-9_-]{1,30}")) throw new ValidationException("Vendor ID may contain letters, digits, '-' and '_'");
        v.setVendorId(id);
        v.setName(requireText(v.getName(), "Vendor name"));
    }

    @Override
    public void addVendor(Vendor v) {
        require(Permission.MANAGE_VENDORS);
        validate(v);
        guardRun(() -> {
            if (vendorDAO.findById(v.getVendorId()) != null) {
                throw new ValidationException("Vendor ID " + v.getVendorId() + " already exists");
            }
            vendorDAO.save(v);
        });
    }

    @Override
    public void updateVendor(Vendor v) {
        require(Permission.MANAGE_VENDORS);
        validate(v);
        guardRun(() -> {
            if (vendorDAO.findById(v.getVendorId()) == null) {
                throw new ValidationException("Vendor " + v.getVendorId() + " does not exist");
            }
            vendorDAO.update(v);
        });
    }

    @Override
    public void deleteVendor(String id) {
        require(Permission.MANAGE_VENDORS);
        guardRun(() -> vendorDAO.delete(id));
    }

    @Override
    public Vendor getVendor(String id) {
        require(Permission.MANAGE_VENDORS);
        return guard(() -> vendorDAO.findById(id));
    }

    @Override
    public List<Vendor> listVendors() {
        require(Permission.MANAGE_VENDORS);
        return guard(vendorDAO::findAll);
    }

    @Override
    public void linkProduct(String vendorId, String productId) {
        require(Permission.MANAGE_VENDORS);
        guardRun(() -> {
            Vendor v = vendorDAO.findById(vendorId);
            Product p = productDAO.findById(productId);
            if (v == null) throw new ValidationException("Vendor " + vendorId + " does not exist");
            if (p == null) throw new ValidationException("Product " + productId + " does not exist");
            if (v.getProducts().contains(p)) throw new ValidationException(v.getName() + " already supplies " + p.getName());
            List<Product> products = new ArrayList<>(v.getProducts());
            products.add(p);
            v.setProducts(products);
            vendorDAO.update(v);
        });
    }

    @Override
    public void unlinkProduct(String vendorId, String productId) {
        require(Permission.MANAGE_VENDORS);
        guardRun(() -> {
            Vendor v = vendorDAO.findById(vendorId);
            if (v == null) throw new ValidationException("Vendor " + vendorId + " does not exist");
            List<Product> products = new ArrayList<>(v.getProducts());
            products.removeIf(p -> p.getProductId().equals(productId));
            v.setProducts(products);
            vendorDAO.update(v);
        });
    }
}
