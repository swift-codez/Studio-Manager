package com.vcms.studio.service;

import com.vcms.studio.entity.GoogleDriveAccount;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface StorageService {

    String uploadOriginal(MultipartFile file, String folderId);

    String uploadCompressed(MultipartFile file, String folderId);

    String findOrCreateFolder(String name, String parentId);

    String getOrCreateClientsFolder();

    String createRootFolder(String accessToken);

    void makeFolderPublic(Long folderId);

    void saveDriveAccount(GoogleDriveAccount account);

    boolean isDriveConnected(java.util.UUID photographerId);

    String uploadProfilePicture(MultipartFile file, UUID photographerId);

    void deleteFile(String fileUrl);
}