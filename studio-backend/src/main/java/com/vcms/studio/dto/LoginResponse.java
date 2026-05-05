package com.vcms.studio.dto;

public class LoginResponse {
    private String token;
    private Long photographerId;

    public LoginResponse(String token, Long photographerId) {
        this.token = token;
        this.photographerId = photographerId;
    }

    public String getToken() { return token; }
    public Long getPhotographerId() { return photographerId; }
}