package com.pos.model;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

/** A product category (Hibernate entity, table {@code category}). */
@Entity
@Table(name = "category")
public class Category implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "category_id")
    private int categoryId;

    @Column(name = "name", nullable = false, unique = true)
    private String name;

    public Category() { }

    public Category(String name) { this.name = name; }

    public Category(int categoryId, String name) {
        this.categoryId = categoryId;
        this.name = name;
    }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Category c && categoryId == c.categoryId && Objects.equals(name, c.name);
    }

    @Override
    public int hashCode() { return Objects.hash(categoryId, name); }

    @Override
    public String toString() { return name; }
}
