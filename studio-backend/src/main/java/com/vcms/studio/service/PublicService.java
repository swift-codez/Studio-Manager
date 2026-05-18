package com.vcms.studio.service;

import com.vcms.studio.entity.*;
import com.vcms.studio.repository.ProfileRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class PublicService {

    private final AccessTokenService tokenService;
    private final ProfileRepository profileRepo;

    public PublicService(AccessTokenService tokenService,
                         ProfileRepository profileRepo) {
        this.tokenService = tokenService;
        this.profileRepo = profileRepo;
    }

    public PhotographerProfile getProfileByToken(String token) {

        AccessToken accessToken = tokenService.getByToken(token);

        Long photographerId =
                accessToken.getEvent()
                        .getClient()
                        .getPhotographer()
                        .getId();

        return profileRepo.findByPhotographerId(photographerId)
                .orElseThrow(() -> new RuntimeException("Profile not found"));
    }
}