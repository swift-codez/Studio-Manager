package com.vcms.studio.dto;

import java.util.UUID;

public class PublicPhotoDTO {

    private UUID id;
    private String compressedUrl;
    private String originalUrl;

    public PublicPhotoDTO(UUID id, String compressedUrl, String originalUrl) {
        this.id = id;
        this.compressedUrl = compressedUrl;
        this.originalUrl = originalUrl;
    }

    public UUID getId() { return id; }
    public String getCompressedUrl() { return compressedUrl; }
    public String getOriginalUrl() { return originalUrl; }
}