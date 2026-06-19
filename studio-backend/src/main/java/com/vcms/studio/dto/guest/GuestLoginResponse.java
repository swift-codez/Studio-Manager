package com.vcms.studio.dto.guest;

import java.util.UUID;

public class GuestLoginResponse {
    public String accessToken;
    public UUID   guestId;
    public UUID   eventId;

    public GuestLoginResponse(String accessToken, UUID guestId, UUID eventId) {
        this.accessToken = accessToken;
        this.guestId     = guestId;
        this.eventId     = eventId;
    }
}
