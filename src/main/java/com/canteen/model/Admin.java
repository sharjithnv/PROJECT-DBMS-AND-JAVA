package com.canteen.model;

import java.sql.Timestamp;

/**
 * Admin domain model extending abstract User.
 * Demonstrates OOP Inheritance and Encapsulation.
 */
public class Admin extends User {
    private String username;
    private String passwordHash;
    private String role; // CANTEEN_STAFF, CANTEEN_MANAGER, ADMIN

    public Admin() {
        super();
    }

    public Admin(int adminId, String username, String passwordHash, String fullName, String role, Timestamp createdAt) {
        super(adminId, fullName, createdAt);
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role != null ? role : "CANTEEN_STAFF";
    }

    public int getAdminId() {
        return getId();
    }

    public void setAdminId(int adminId) {
        setId(adminId);
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void setRole(String role) {
        this.role = role;
    }

    @Override
    public String getRole() {
        return role;
    }

    @Override
    public String getIdentifier() {
        return username;
    }

    @Override
    public String getDisplayTitle() {
        return getFullName() + " [" + role + "]";
    }

    @Override
    public String toString() {
        return "Admin{" +
                "id=" + getId() +
                ", username='" + username + '\'' +
                ", fullName='" + getFullName() + '\'' +
                ", role='" + role + '\'' +
                '}';
    }
}

