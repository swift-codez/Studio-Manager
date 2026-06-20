package com.vcms.studio.dto.photographer;

import jakarta.validation.constraints.NotBlank;

public class PhotographerLoginRequest {
    @NotBlank(message = "Username is required")
    public String username;

    @NotBlank(message = "Password is required")
    public String password;
}
