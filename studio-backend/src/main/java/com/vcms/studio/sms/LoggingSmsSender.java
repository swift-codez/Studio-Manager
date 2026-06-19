package com.vcms.studio.sms;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Development stub — logs the OTP to the console instead of sending a real SMS.
 * Replace this bean with a real provider (Twilio, MSG91, AWS SNS) when ready.
 */
@Component
public class LoggingSmsSender implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingSmsSender.class);

    @Override
    public void send(String toPhoneNumber, String message) {
        log.info("[SMS STUB] To: {} | Message: {}", toPhoneNumber, message);
    }
}
