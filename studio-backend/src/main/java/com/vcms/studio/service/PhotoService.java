package com.vcms.studio.service;

import com.vcms.studio.dto.PublicPhotoDTO;
import com.vcms.studio.entity.*;
import com.vcms.studio.repository.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class PhotoService {

    @Autowired
    private AccessTokenRepository tokenRepo;

    private final PhotoRepository photoRepo;
    private final FolderRepository folderRepo;
    private final GoogleDriveService driveService;
    private final B2StorageService b2Service;

    public PhotoService(
            PhotoRepository photoRepo,
            FolderRepository folderRepo,
            GoogleDriveService driveService,
            B2StorageService b2Service
    ) {
        this.photoRepo = photoRepo;
        this.folderRepo = folderRepo;
        this.driveService = driveService;
        this.b2Service = b2Service;
    }

    private String uploadWithRetry(UploadTask task) throws Exception {
        int retries = 3;
        for (int i = 0; i < retries; i++) {
            try {
                return task.run();
            } catch (Exception e) {
                if (i == retries - 1) throw e;
                System.out.println("Retrying upload... " + (i + 1));
                Thread.sleep(2000);
            }
        }
        throw new RuntimeException("Upload failed after retries");
    }

    @FunctionalInterface
    interface UploadTask {
        String run() throws Exception;
    }

    @Transactional
    public void savePhoto(Folder folder, String originalFileId, String compressedUrl) {
        Photo photo = new Photo();
        photo.setFolder(folder);
        photo.setOriginalUrl(originalFileId);
        photo.setCompressedUrl(compressedUrl);
        photoRepo.save(photo);
    }

    public void uploadPhotos(Long folderId, MultipartFile[] files, MultipartFile[] compressed) {

        Folder folder = folderRepo.findById(folderId).orElseThrow();
        Event event = folder.getEvent();
        Client client = event.getClient();

        // STEP 1: Ensure Drive folder hierarchy for originals
        String clientsFolderId = driveService.getOrCreateClientsFolder();
        String clientFolderId = driveService.findOrCreateFolder(client.getName(), clientsFolderId);
        String eventFolderId = driveService.findOrCreateFolder(event.getName(), clientFolderId);

        if (folder.getDriveFolderId() == null) {
            String driveFolderId = driveService.findOrCreateFolder(folder.getName(), eventFolderId);
            folder.setDriveFolderId(driveFolderId);
            folderRepo.save(folder);
        }

        String driveFolderId = folder.getDriveFolderId();

        if (driveFolderId == null) {
            throw new RuntimeException("Drive folder not initialized properly");
        }

        // STEP 2: Upload files — original to Drive, compressed to B2
        for (int i = 0; i < files.length; i++) {

            MultipartFile original = files[i];
            MultipartFile compressedFile = compressed[i];

            if (original.isEmpty() || compressedFile.isEmpty()) continue;

            try {

                // Original → Drive (for zip download)
                final MultipartFile originalFinal = original;
                final String driveFolderIdFinal = driveFolderId;
                String originalFileId = uploadWithRetry(() ->
                        driveService.uploadOriginal(originalFinal, driveFolderIdFinal)
                );

                // Compressed (already compressed by browser) → B2
                final MultipartFile compressedFinal = compressedFile;
                String compressedUrl = uploadWithRetry(() ->
                        b2Service.uploadCompressed(compressedFinal, driveFolderIdFinal)
                );

                Photo photo = new Photo();
                photo.setFolder(folder);
                photo.setOriginalUrl(originalFileId);   // Drive file ID
                photo.setCompressedUrl(compressedUrl);  // Full B2 URL

                savePhoto(folder, originalFileId, compressedUrl);

                Thread.sleep(500);

            } catch (Exception e) {
                System.out.println("FAILED FILE: " + original.getOriginalFilename());
                e.printStackTrace();
            }
        }
    }

    public List<Photo> getPhotos(Long folderId) {
        return photoRepo.findByFolderId(folderId);
    }

    public Photo getPhotoById(Long id) {
        return photoRepo.findById(id).orElseThrow();
    }

    public List<PublicPhotoDTO> getPhotosForPublic(String tokenValue, Long folderId) {

        AccessToken token = tokenRepo.findByToken(tokenValue).orElseThrow();
        Folder folder = folderRepo.findById(folderId).orElseThrow();

        if (!folder.getEvent().getId().equals(token.getEvent().getId())) {
            throw new RuntimeException("Invalid folder access");
        }

        List<Photo> photos = photoRepo.findByFolderId(folderId);

        return photos.stream().map(photo -> new PublicPhotoDTO(
                photo.getId(),
                photo.getCompressedUrl(),
                "https://lh3.googleusercontent.com/d/" + photo.getOriginalUrl()
        )).toList();
    }
}