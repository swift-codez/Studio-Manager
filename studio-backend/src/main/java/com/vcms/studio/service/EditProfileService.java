package com.vcms.studio.service;

import com.vcms.studio.entity.PhotographerProfile;
import com.vcms.studio.repository.ProfileRepository;
import org.springframework.stereotype.Service;

@Service
public class EditProfileService {
    private ProfileRepository profileRepo;

    EditProfileService(ProfileRepository profileRepo) {
        this.profileRepo = profileRepo;
    }

    public PhotographerProfile getProfile(Long id) {
        return profileRepo.findByPhotographerId(id)
                .orElseThrow(() -> new RuntimeException("Profile not found"));
    }

    public PhotographerProfile setUsername(Long id ,String name) {
        PhotographerProfile profile = profileRepo.findByPhotographerId(id)
                .orElseThrow();

        profile.setUserName(name);

        return profileRepo.save(profile);
    }

    public PhotographerProfile setSocialmediaUrl(Long id ,String url) {
        PhotographerProfile profile = profileRepo.findByPhotographerId(id)
                .orElseThrow(() -> new RuntimeException("Profile not found"));

        profile.setSocialmediaUrl(url);

        return profileRepo.save(profile);
    }

    public PhotographerProfile setProfilePicture(Long id ,String url) {

        PhotographerProfile profile = profileRepo.findByPhotographerId(id)
                .orElseThrow();

        profile.setProfilePicture(url);

        return profileRepo.save(profile);
    }

    public PhotographerProfile setStudioName(Long id ,String name) {
        PhotographerProfile profile = profileRepo.findByPhotographerId(id)
                .orElseThrow();

        profile.setStudioName(name);

        return profileRepo.save(profile);
    }
}
