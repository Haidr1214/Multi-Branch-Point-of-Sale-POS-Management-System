package com.pos.model;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** A supplier (Hibernate entity). Many-to-many with {@link Product} through {@code vendor_product}. */
@Entity
@Table(name = "vendor")
public class Vendor implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "vendor_id")
    private String vendorId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "contact_info")
    private String contactInfo;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "vendor_product",
            joinColumns = @JoinColumn(name = "vendor_id"),
            inverseJoinColumns = @JoinColumn(name = "product_id"))
    private List<Product> products = new ArrayList<>();

    public Vendor() { }

    public Vendor(String vendorId, String name, String contactInfo) {
        this.vendorId = vendorId;
        this.name = name;
        this.contactInfo = contactInfo;
    }

    /** Adds a supplied product (ignored if already present). */
    public void addProduct(Product p) {
        if (p != null && !products.contains(p)) products.add(p);
    }

    /** Removes a supplied product. */
    public void removeProduct(Product p) { products.remove(p); }

    /** @return true if the vendor supplies at least one product */
    public boolean hasProducts() { return !products.isEmpty(); }

    public String getVendorId() { return vendorId; }
    public void setVendorId(String vendorId) { this.vendorId = vendorId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getContactInfo() { return contactInfo; }
    public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }
    public List<Product> getProducts() { return products; }
    public void setProducts(List<Product> products) { this.products = products; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Vendor v && Objects.equals(vendorId, v.vendorId);
    }

    @Override
    public int hashCode() { return Objects.hash(vendorId); }

    @Override
    public String toString() { return name; }
}
