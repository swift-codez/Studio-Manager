package com.vcms.studio.controller;

import com.vcms.studio.entity.AccessToken;
import com.vcms.studio.enums.AccessType;
import com.vcms.studio.service.AccessTokenService;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@CrossOrigin(origins = "http://localhost:3000")
@RestController
@RequestMapping("/api/access-tokens")
public class AccessTokenController {

    private final AccessTokenService service;

    public AccessTokenController(AccessTokenService service) {
        this.service = service;
    }

//    @PostMapping("/generate/{eventId}")
//    public AccessToken generate(@PathVariable Long eventId) {
//        return service.generateToken(eventId);
//    }

    @PostMapping("/generate/{eventId}/{type}")
    public AccessToken generateWithType(@PathVariable UUID eventId,
                                        @PathVariable AccessType type) {
        return service.generateToken(eventId, type);
    }
}
