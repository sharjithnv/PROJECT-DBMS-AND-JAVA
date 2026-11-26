package com.canteen.model;

import java.sql.Timestamp;

/**
 * Abstract base class demonstrating OOP Abstraction and Polymorphism.
 * Subclasses: Student and Admin.
 */
public abstract class User {
    private int id;
    private String fullName;
    private Timestamp createdAt;

    public User() {
    }

    public User(int id, String fullName, Timestamp createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Polymorphic method overridden by subclasses.
     *
     * @return User role ("STUDENT", "CANTEEN_STAFF", "CANTEEN_MANAGER", etc.)
     */
    public abstract String getRole();

    /**
     * Polymorphic identifier (Roll Number for Student, Username for Admin).
     */
    public abstract String getIdentifier();

    /**
     * Polymorphic user display string for headers and dialogs.
     */
    public abstract String getDisplayTitle();
}

