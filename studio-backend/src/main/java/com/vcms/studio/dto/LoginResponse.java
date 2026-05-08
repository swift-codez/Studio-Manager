package com.vcms.studio.dto;

public class LoginResponse {
    private String accessToken;
    private String refreshToken;
    private Long photographerId;

    public LoginResponse(String accessToken, String refreshToken, Long photographerId) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.photographerId = photographerId;
    }

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }

    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }

    public Long getPhotographerId() { return photographerId; }
    public void setPhotographerId(Long photographerId) { this.photographerId = photographerId; }
}