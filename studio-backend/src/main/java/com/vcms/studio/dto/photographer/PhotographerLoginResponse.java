package com.vcms.studio.dto.photographer;

import java.util.UUID;

public class PhotographerLoginResponse {
    public String accessToken;
    public UUID   photographerId;

    public PhotographerLoginResponse(String accessToken, UUID photographerId) {
        this.accessToken    = accessToken;
        this.photographerId = photographerId;
    }
}
