package com.pos.business.service;

import com.pos.model.Vendor;
import java.util.List;

/** Vendor records and vendor-product links. */
public interface VendorService {
    void addVendor(Vendor v);
    void updateVendor(Vendor v);
    void deleteVendor(String id);
    Vendor getVendor(String id);
    List<Vendor> listVendors();
    void linkProduct(String vendorId, String productId);
    void unlinkProduct(String vendorId, String productId);
}
