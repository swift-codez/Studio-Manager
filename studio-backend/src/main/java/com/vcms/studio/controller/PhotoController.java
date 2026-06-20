package com.vcms.studio.controller;

import com.vcms.studio.dto.PublicPhotoDTO;
import com.vcms.studio.entity.Photo;
import com.vcms.studio.repository.AccessTokenRepository;
import com.vcms.studio.service.PhotoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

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

    @PostMapping("/upload")
    public String uploadPhotos(
            @RequestParam UUID folderId,
            @RequestParam MultipartFile[] files,
            @RequestParam MultipartFile[] compressed
    ) {
        try {
            service.uploadPhotos(folderId, files, compressed);
            return "SUCCESS";
        } catch (RuntimeException e) {
            String msg = e.getMessage();
            if (msg != null && (
                    msg.startsWith("FOLDER_LIMIT_EXCEEDED") ||
                            msg.startsWith("EVENT_LIMIT_EXCEEDED")  ||
                            msg.startsWith("USER_STORAGE_EXCEEDED")
            )) {
                return msg; // frontend will parse and show this
            }
            if (msg != null && msg.contains("Drive not connected")) {
                return "DRIVE_NOT_CONNECTED";
            }
            throw e;
        }
    }

    @GetMapping("/folder/{folderId}")
    public List<PublicPhotoDTO> getPhotos(@PathVariable UUID folderId) {

        List<Photo> photos = service.getPhotos(folderId);

        return photos.stream().map(photo -> new PublicPhotoDTO(
                photo.getId(),
                photo.getCompressedUrl(),
                "https://lh3.googleusercontent.com/d/" + photo.getOriginalUrl()
        )).toList();
    }

    @GetMapping("/folder/{folderId}/paged")
    public Page<PublicPhotoDTO> getPhotosPaged(
            @PathVariable UUID folderId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        PageRequest pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        return service.getPhotosPaged(folderId, pageable)
                .map(photo -> new PublicPhotoDTO(
                        photo.getId(),
                        photo.getCompressedUrl(),
                        "https://lh3.googleusercontent.com/d/" + photo.getOriginalUrl()
                ));
    }

    @GetMapping("/original/{photoId}")
    public ResponseEntity<String> getOriginal(@PathVariable UUID photoId) {
        Photo photo = service.getPhotoById(photoId);
        String imageUrl = "https://lh3.googleusercontent.com/d/" + photo.getOriginalUrl();
        return ResponseEntity.ok(imageUrl);
    }

    @GetMapping("/compressed/{photoId}")
    public ResponseEntity<String> getCompressed(@PathVariable UUID photoId) {
        Photo photo = service.getPhotoById(photoId);
        return ResponseEntity.ok(photo.getCompressedUrl());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePhoto(@PathVariable UUID id) {
        service.deletePhoto(id);
        return ResponseEntity.noContent().build();
    }
}