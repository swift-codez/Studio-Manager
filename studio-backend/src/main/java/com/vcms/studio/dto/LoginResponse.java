package com.vcms.studio.dto;

import java.util.UUID;

public class LoginResponse {
    private String accessToken;
    private UUID photographerId;

    // refreshToken is gone — it lives in the httpOnly cookie now

    public LoginResponse(String accessToken, UUID photographerId) {
        this.accessToken = accessToken;
        this.photographerId = photographerId;
    }

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }

    public UUID getPhotographerId() { return photographerId; }
    public void setPhotographerId(UUID photographerId) { this.photographerId = photographerId; }
}