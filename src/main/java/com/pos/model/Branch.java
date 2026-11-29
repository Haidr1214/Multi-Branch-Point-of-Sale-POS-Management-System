package com.pos.model;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

/**
 * A store branch (Hibernate entity, table {@code branch}).
 * The employee count is derived from the users of the branch and is never stored.
 */
@Entity
@Table(name = "branch")
public class Branch implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "branch_code")
    private String branchCode;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "city", nullable = false)
    private String city;

    @Column(name = "address")
    private String address;

    @Column(name = "phone")
    private String phone;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    /** Derived value, filled in by the service layer. */
    @Transient
    private int employeeCount;

    public Branch() { }

    public Branch(String branchCode, String name, String city, String address, String phone) {
        this.branchCode = branchCode;
        this.name = name;
        this.city = city;
        this.address = address;
        this.phone = phone;
    }

    /** @return true if the branch is active and may be used for operations */
    public boolean isOperational() { return active; }

    /** @return "address, city" (skipping a blank address) */
    public String getFullAddress() {
        return (address == null || address.isBlank()) ? city : address + ", " + city;
    }

    public void activate() { this.active = true; }
    public void deactivate() { this.active = false; }

    public String getBranchCode() { return branchCode; }
    public void setBranchCode(String branchCode) { this.branchCode = branchCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getEmployeeCount() { return employeeCount; }
    public void setEmployeeCount(int employeeCount) { this.employeeCount = employeeCount; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Branch b && Objects.equals(branchCode, b.branchCode);
    }

    @Override
    public int hashCode() { return Objects.hash(branchCode); }

    @Override
    public String toString() { return branchCode + " - " + name; }
}
