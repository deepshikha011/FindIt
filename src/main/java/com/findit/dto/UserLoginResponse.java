package com.findit.dto;

import com.findit.enums.UserRole;

public class UserLoginResponse {

    private Long id;
    private String fullName;
    private String email;
    private UserRole role;
    private String token;

    public UserLoginResponse(
            Long id,
            String fullName,
            String email,
            UserRole role,
            String token) {

        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.token = token;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public UserRole getRole() {
        return role;
    }

    public String getToken() {
        return token;
    }
}