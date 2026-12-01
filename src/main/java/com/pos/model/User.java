package com.pos.model;

import java.io.Serializable;

/**
 * Abstract base of all system users. Concrete subclasses fix the {@link Role}.
 * The password is only ever held as a BCrypt hash.
 */
public abstract class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private String username;
    private String name;
    private String email;
    private String passwordHash;
    private Role role;
    private String branchCode;
    private double salary;

    protected User(Role role) {
        this.role = role;
    }

    /**
     * Checks the basic invariants of a user.
     *
     * @throws IllegalArgumentException if a field is missing or invalid
     */
    public void validate() {
        if (isBlank(username)) throw new IllegalArgumentException("Username is required");
        if (isBlank(name)) throw new IllegalArgumentException("Name is required");
        if (isBlank(email) || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            throw new IllegalArgumentException("A valid email address is required");
        if (role == null) throw new IllegalArgumentException("Role is required");
        if (salary < 0) throw new IllegalArgumentException("Salary cannot be negative");
        if (role != Role.SUPER_ADMIN && isBlank(branchCode))
            throw new IllegalArgumentException("A branch is required for " + role.getDisplayName());
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getBranchCode() { return branchCode; }
    public void setBranchCode(String branchCode) { this.branchCode = branchCode; }
    public double getSalary() { return salary; }
    public void setSalary(double salary) { this.salary = salary; }

    @Override
    public String toString() {
        return name + " (" + username + ")";
    }
}
