package com.vcms.studio.dto;

public class PublicClientRegisterDTO {
    public String name;
    public String phone;
    public String otp;    // 6-digit code verified before registration is saved
    public String token;  // gallery access token
    // email intentionally removed — not collected from gallery visitors
}
