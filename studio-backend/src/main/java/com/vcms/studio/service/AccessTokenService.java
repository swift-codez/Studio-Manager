package com.vcms.studio.service;

import com.vcms.studio.entity.*;
import com.vcms.studio.enums.AccessType;
import com.vcms.studio.repository.*;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AccessTokenService {

    private final AccessTokenRepository tokenRepo;
    private final EventRepository eventRepo;

    public AccessTokenService(
            AccessTokenRepository tokenRepo,
            EventRepository eventRepo) {
        this.tokenRepo = tokenRepo;
        this.eventRepo = eventRepo;
    }

    public AccessToken generateToken(Long eventId, AccessType type) {

        Event event =
                eventRepo.findById(eventId)
                        .orElseThrow();

        AccessToken token = new AccessToken();
        token.setEvent(event);
        token.setToken(UUID.randomUUID().toString());
        token.setAccessType(type);

        return tokenRepo.save(token);
    }

    public AccessToken getByToken(String token) {
        return tokenRepo.findByToken(token)
                .orElseThrow();
    }
}
