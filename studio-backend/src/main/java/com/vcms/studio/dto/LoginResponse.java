package com.vcms.studio.dto;

import java.util.UUID;

public class LoginResponse {
    private String accessToken;
    private String refreshToken;
    private UUID photographerId;

    public LoginResponse(String accessToken, String refreshToken, UUID photographerId) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.photographerId = photographerId;
    }

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }

    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }

    public UUID getPhotographerId() { return photographerId; }
    public void setPhotographerId(UUID photographerId) { this.photographerId = photographerId; }
}