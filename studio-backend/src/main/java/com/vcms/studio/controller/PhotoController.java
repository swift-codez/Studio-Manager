package com.vcms.studio.controller;

import com.vcms.studio.dto.PublicPhotoDTO;
import com.vcms.studio.entity.Photo;
import com.vcms.studio.repository.AccessTokenRepository;
import com.vcms.studio.service.PhotoService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
@RestController
@RequestMapping("/api/photos")
public class PhotoController {

    private final PhotoService service;
    private final AccessTokenRepository accessTokenRepository;

    public PhotoController(
            PhotoService service,
            AccessTokenRepository accessTokenRepository
    ) {
        this.service = service;
        this.accessTokenRepository = accessTokenRepository;
    }

    // -----------------------------
    // Upload photos
    // -----------------------------
    @PostMapping("/upload")
    public String uploadPhotos(
            @RequestParam Long folderId,
            @RequestParam MultipartFile[] files
    ) {

        try {

            service.uploadPhotos(folderId, files);
            return "SUCCESS";

        } catch (RuntimeException e) {

            if (e.getMessage().contains("Drive not connected")) {
                return "DRIVE_NOT_CONNECTED";
            }

            throw e;
        }
    }

    // -----------------------------
    // Get photos inside folder
    // -----------------------------
    @GetMapping("/folder/{folderId}")
    public List<PublicPhotoDTO> getPhotos(@PathVariable Long folderId) {

        List<Photo> photos = service.getPhotos(folderId);

        return photos.stream().map(photo -> {

            String compressed =
                    "https://lh3.googleusercontent.com/d/" + photo.getCompressedUrl();

            String original =
                    "https://lh3.googleusercontent.com/d/" + photo.getOriginalUrl();

            return new PublicPhotoDTO(
                    photo.getId(),
                    compressed,
                    original
            );

        }).toList();
    }

    // -----------------------------
    // VIEW ORIGINAL (RETURN URL)
    // -----------------------------
    @GetMapping("/original/{photoId}")
    public ResponseEntity<String> getOriginal(@PathVariable Long photoId) {

        Photo photo = service.getPhotoById(photoId);

        String imageUrl =
                "https://lh3.googleusercontent.com/d/" + photo.getOriginalUrl();

        return ResponseEntity.ok(imageUrl);
    }

    // -----------------------------
    // VIEW COMPRESSED (RETURN URL)
    // -----------------------------
    @GetMapping("/compressed/{photoId}")
    public ResponseEntity<String> getCompressed(@PathVariable Long photoId) {

        Photo photo = service.getPhotoById(photoId);

        String imageUrl =
                "https://lh3.googleusercontent.com/d/" + photo.getCompressedUrl();

        return ResponseEntity.ok(imageUrl);
    }
}