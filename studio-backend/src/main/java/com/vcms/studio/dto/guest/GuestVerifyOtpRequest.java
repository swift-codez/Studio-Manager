package com.vcms.studio.dto.guest;

import java.util.UUID;

public class GuestVerifyOtpRequest {
    public String phoneNumber;
    public String otp;
    public UUID   eventId;
    public String name;   // captured on first visit; ignored on subsequent visits
}
