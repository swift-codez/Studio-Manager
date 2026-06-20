package com.vcms.studio.dto.photographer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class PhotographerCompleteSignupRequest {
    @NotBlank(message = "Signup token is required")
    public String signupToken;

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 30, message = "Username must be between 3 and 30 characters")
    public String username;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    public String password;
}
