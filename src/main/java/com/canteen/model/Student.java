package com.canteen.model;

import java.sql.Timestamp;

/**
 * Student domain model extending abstract User.
 * Demonstrates OOP Inheritance and Encapsulation.
 */
public class Student extends User {
    private String rollNo;
    private String email;
    private String phone;
    private String passwordHash;

    public Student() {
        super();
    }

    public Student(int studentId, String rollNo, String fullName, String email, String phone, String passwordHash, Timestamp createdAt) {
        super(studentId, fullName, createdAt);
        this.rollNo = rollNo;
        this.email = email;
        this.phone = phone;
        this.passwordHash = passwordHash;
    }

    public int getStudentId() {
        return getId();
    }

    public void setStudentId(int studentId) {
        setId(studentId);
    }

    public String getRollNo() {
        return rollNo;
    }

    public void setRollNo(String rollNo) {
        this.rollNo = rollNo;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    @Override
    public String getRole() {
        return "STUDENT";
    }

    @Override
    public String getIdentifier() {
        return rollNo;
    }

    @Override
    public String getDisplayTitle() {
        return getFullName() + " (" + rollNo + ")";
    }

    @Override
    public String toString() {
        return "Student{" +
                "id=" + getId() +
                ", rollNo='" + rollNo + '\'' +
                ", fullName='" + getFullName() + '\'' +
                ", email='" + email + '\'' +
                ", phone='" + phone + '\'' +
                '}';
    }
}

