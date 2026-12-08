package com.college.model;

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * POJO representing a Student (or Admin user) in the {@code students} table.
 */
public class Student implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String ROLE_STUDENT = "STUDENT";
    public static final String ROLE_ADMIN = "ADMIN";

    private int id;
    private String name;
    private String email;
    private String password;
    private String mobile;
    private String role;
    private Timestamp createdAt;

    public Student() {
        this.role = ROLE_STUDENT;
    }

    public Student(int id, String name, String email, String password, String mobile, String role) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.mobile = mobile;
        this.role = (role == null || role.isBlank()) ? ROLE_STUDENT : role;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public boolean isAdmin() {
        return ROLE_ADMIN.equalsIgnoreCase(this.role);
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
