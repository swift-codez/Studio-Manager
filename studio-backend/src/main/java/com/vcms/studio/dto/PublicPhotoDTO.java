package com.vcms.studio.dto;

public class PublicPhotoDTO {

    private Long id;
    private String compressedUrl;
    private String originalUrl;

    public PublicPhotoDTO(Long id, String compressedUrl, String originalUrl) {
        this.id = id;
        this.compressedUrl = compressedUrl;
        this.originalUrl = originalUrl;
    }

    public Long getId() { return id; }
    public String getCompressedUrl() { return compressedUrl; }
    public String getOriginalUrl() { return originalUrl; }
}