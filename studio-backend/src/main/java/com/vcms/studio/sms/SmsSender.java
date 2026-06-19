package com.vcms.studio.sms;

/**
 * Abstraction over SMS delivery. Swap the implementation bean
 * (Twilio / MSG91 / AWS SNS) without touching any service code.
 */
public interface SmsSender {

    /**
     * Send a text message to the given phone number.
     *
     * @param toPhoneNumber  E.164 format recommended (e.g. "+919876543210")
     * @param message        Plain-text message body
     */
    void send(String toPhoneNumber, String message);
}
