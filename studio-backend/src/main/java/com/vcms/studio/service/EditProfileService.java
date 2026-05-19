package com.vcms.studio.service;

import com.vcms.studio.entity.PhotographerProfile;
import com.vcms.studio.repository.ProfileRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
public class EditProfileService {
    private ProfileRepository profileRepo;
    private StorageService storageService;

    EditProfileService(ProfileRepository profileRepo, @Qualifier("b2StorageService") StorageService storageService) {
        this.profileRepo = profileRepo;
        this.storageService = storageService;
    }

    public PhotographerProfile getProfile(UUID id) {
        return profileRepo.findByPhotographerId(id)
                .orElseThrow(() -> new RuntimeException("Profile not found"));
    }

    public PhotographerProfile setUsername(UUID id , String name) {
        PhotographerProfile profile = profileRepo.findByPhotographerId(id)
                .orElseThrow();

        profile.setUserName(name);

        return profileRepo.save(profile);
    }

    public PhotographerProfile setSocialmediaUrl(UUID id , String url) {
        PhotographerProfile profile = profileRepo.findByPhotographerId(id)
                .orElseThrow(() -> new RuntimeException("Profile not found"));

        profile.setSocialmediaUrl(url);

        return profileRepo.save(profile);
    }

    public PhotographerProfile uploadAndSetProfilePicture(UUID id, MultipartFile file) {
        PhotographerProfile profile = profileRepo.findByPhotographerId(id)
                .orElseThrow(() -> new RuntimeException("Profile not found"));

        // Delete old picture from B2 if it exists
        String oldPicture = profile.getProfilePicture();
        if (oldPicture != null && !oldPicture.isBlank()) {
            storageService.deleteFile(oldPicture);
        }

        // Upload new picture and save URL
        String newUrl = storageService.uploadProfilePicture(file, id);
        profile.setProfilePicture(newUrl);

        return profileRepo.save(profile);
    }

    public PhotographerProfile setStudioName(UUID id , String name) {
        PhotographerProfile profile = profileRepo.findByPhotographerId(id)
                .orElseThrow();

        profile.setStudioName(name);

        return profileRepo.save(profile);
    }
}
