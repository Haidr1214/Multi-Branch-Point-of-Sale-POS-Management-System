package com.pos.model;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

/** A sellable product (Hibernate entity, table {@code product}). Stock lives in {@link BranchInventory}. */
@Entity
@Table(name = "product")
public class Product implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "product_id")
    private String productId;

    @Column(name = "name", nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(name = "original_price", nullable = false)
    private double originalPrice;

    @Column(name = "sale_price", nullable = false)
    private double salePrice;

    @Column(name = "price_by_unit")
    private double priceByUnit;

    @Column(name = "price_by_carton")
    private double priceByCarton;

    public Product() { }

    public Product(String productId, String name, Category category, double originalPrice,
                   double salePrice, double priceByUnit, double priceByCarton) {
        this.productId = productId;
        this.name = name;
        this.category = category;
        this.originalPrice = originalPrice;
        this.salePrice = salePrice;
        this.priceByUnit = priceByUnit;
        this.priceByCarton = priceByCarton;
    }

    /** @return profit per unit as a percentage of the original price (0 if the original price is 0) */
    public double getProfitMargin() {
        return originalPrice == 0 ? 0 : (salePrice - originalPrice) / originalPrice * 100.0;
    }

    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public double getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(double originalPrice) { this.originalPrice = originalPrice; }
    public double getSalePrice() { return salePrice; }
    public void setSalePrice(double salePrice) { this.salePrice = salePrice; }
    public double getPriceByUnit() { return priceByUnit; }
    public void setPriceByUnit(double priceByUnit) { this.priceByUnit = priceByUnit; }
    public double getPriceByCarton() { return priceByCarton; }
    public void setPriceByCarton(double priceByCarton) { this.priceByCarton = priceByCarton; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Product p && Objects.equals(productId, p.productId);
    }

    @Override
    public int hashCode() { return Objects.hash(productId); }

    @Override
    public String toString() { return name + " (" + productId + ")"; }
}
