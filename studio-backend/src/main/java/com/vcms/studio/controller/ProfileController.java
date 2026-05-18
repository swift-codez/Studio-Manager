package com.vcms.studio.controller;

import com.vcms.studio.entity.PhotographerProfile;
import com.vcms.studio.service.EditProfileService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final EditProfileService service;

    public ProfileController(EditProfileService service) {
        this.service = service;
    }

    // ✅ GET PROFILE
    @GetMapping("/{id}")
    public PhotographerProfile getProfile(@PathVariable Long id) {
        return service.getProfile(id);
    }

    // ✅ UPDATE USERNAME
    @PutMapping("/{id}/username")
    public PhotographerProfile setUsername(@PathVariable Long id,
                                           @RequestParam String name) {
        return service.setUsername(id, name);
    }

    // ✅ UPDATE STUDIO NAME
    @PutMapping("/{id}/studio")
    public PhotographerProfile setStudioName(@PathVariable Long id,
                                             @RequestParam String name) {
        return service.setStudioName(id, name);
    }

    // ✅ UPDATE SOCIAL URL
    @PutMapping("/{id}/social")
    public PhotographerProfile setSocial(@PathVariable Long id,
                                         @RequestParam String url) {
        return service.setSocialmediaUrl(id, url);
    }

    // ✅ UPDATE PROFILE PICTURE
    @PutMapping(value = "/{id}/picture", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PhotographerProfile uploadPicture(@PathVariable Long id,
                                             @RequestParam("file") MultipartFile file) {
        return service.uploadAndSetProfilePicture(id, file);
    }
}