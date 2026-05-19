package com.vcms.studio.service;

import com.vcms.studio.dto.PublicPhotoDTO;
import com.vcms.studio.entity.*;
import com.vcms.studio.repository.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Service
public class PhotoService {

    // Limits
    private static final long MAX_PHOTOS_PER_FOLDER = 1000;
    private static final long MAX_PHOTOS_PER_EVENT  = 1500;
    private static final long MAX_BYTES_PER_USER    = 50L * 1024 * 1024 * 1024; // 50GB

//    @Autowired
//    private AccessTokenRepository tokenRepo;
//
//    @Autowired
//    private PhotographerRepository photographerRepo;

    private final PhotoRepository photoRepo;
    private final FolderRepository folderRepo;
    private final GoogleDriveService driveService;
    private final B2StorageService b2Service;
    private final AccessTokenRepository tokenRepo;
    private final PhotographerRepository photographerRepo;

    public PhotoService(
            PhotoRepository photoRepo,
            FolderRepository folderRepo,
            GoogleDriveService driveService,
            B2StorageService b2Service,
            AccessTokenRepository tokenRepo,
            PhotographerRepository photographerRepo
    ) {
        this.photoRepo = photoRepo;
        this.folderRepo = folderRepo;
        this.driveService = driveService;
        this.b2Service = b2Service;
        this.tokenRepo = tokenRepo;
        this.photographerRepo = photographerRepo;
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

    public void uploadPhotos(UUID folderId, MultipartFile[] files, MultipartFile[] compressed) {

        Folder folder = folderRepo.findById(folderId).orElseThrow();
        Event event = folder.getEvent();
        Client client = event.getClient();
        Photographer photographer = client.getPhotographer();

        // ── LIMIT CHECKS ──────────────────────────────────────────

        long folderCount = photoRepo.countByFolderId(folderId);
        if (folderCount + files.length > MAX_PHOTOS_PER_FOLDER) {
            throw new RuntimeException("FOLDER_LIMIT_EXCEEDED: This folder already has "
                    + folderCount + " photos. Max allowed is " + MAX_PHOTOS_PER_FOLDER + ".");
        }

        long eventCount = photoRepo.countByEventId(event.getId());
        if (eventCount + files.length > MAX_PHOTOS_PER_EVENT) {
            throw new RuntimeException("EVENT_LIMIT_EXCEEDED: This event already has "
                    + eventCount + " photos. Max allowed is " + MAX_PHOTOS_PER_EVENT + ".");
        }

        long incomingBytes = 0;
        for (MultipartFile f : files) incomingBytes += f.getSize();

        long currentUserBytes = photoRepo.sumOriginalSizeByPhotographerId(photographer.getId());
        if (currentUserBytes + incomingBytes > MAX_BYTES_PER_USER) {
            long usedGB  = currentUserBytes / (1024 * 1024 * 1024);
            long totalGB = MAX_BYTES_PER_USER  / (1024 * 1024 * 1024);
            throw new RuntimeException("USER_STORAGE_EXCEEDED: You have used "
                    + usedGB + "GB of your " + totalGB + "GB storage limit.");
        }

        // ── DRIVE FOLDER SETUP ────────────────────────────────────

        String clientsFolderId = driveService.getOrCreateClientsFolder();
        String clientFolderId  = driveService.findOrCreateFolder(client.getName(), clientsFolderId);
        String eventFolderId   = driveService.findOrCreateFolder(event.getName(), clientFolderId);

        if (folder.getDriveFolderId() == null) {
            String driveFolderId = driveService.findOrCreateFolder(folder.getName(), eventFolderId);
            folder.setDriveFolderId(driveFolderId);
            folderRepo.save(folder);
        }

        String driveFolderId = folder.getDriveFolderId();

        if (driveFolderId == null) {
            throw new RuntimeException("Drive folder not initialized properly");
        }

        // ── UPLOAD LOOP ───────────────────────────────────────────

        for (int i = 0; i < files.length; i++) {

            MultipartFile original       = files[i];
            MultipartFile compressedFile = compressed[i];

            if (original.isEmpty() || compressedFile.isEmpty()) continue;

            try {
                final MultipartFile originalFinal      = original;
                final MultipartFile compressedFinal    = compressedFile;
                final String        driveFolderIdFinal = driveFolderId;

                String originalFileId = uploadWithRetry(() ->
                        driveService.uploadOriginal(originalFinal, driveFolderIdFinal)
                );

                String compressedUrl = uploadWithRetry(() ->
                        b2Service.uploadCompressed(compressedFinal, driveFolderIdFinal)
                );

                savePhoto(folder, originalFileId, compressedUrl, original.getSize(), photographer);

                Thread.sleep(500);

            } catch (Exception e) {
                System.out.println("FAILED FILE: " + original.getOriginalFilename());
                e.printStackTrace();
            }
        }
    }

    @Transactional
    public void savePhoto(
            Folder folder,
            String originalFileId,
            String compressedUrl,
            long originalSize,
            Photographer photographer
    ) {
        Photo photo = new Photo();
        photo.setFolder(folder);
        photo.setOriginalUrl(originalFileId);
        photo.setCompressedUrl(compressedUrl);
        photo.setOriginalSize(originalSize);
        photoRepo.save(photo);

        // Update photographer's running total
        photographer.setTotalStorageBytes(
                photographer.getTotalStorageBytes() + originalSize
        );
        photographerRepo.save(photographer);
    }

    public List<Photo> getPhotos(UUID folderId) {
        return photoRepo.findByFolderId(folderId);
    }

    public Photo getPhotoById(UUID id) {
        return photoRepo.findById(id).orElseThrow();
    }

    public List<PublicPhotoDTO> getPhotosForPublic(String tokenValue, UUID folderId) {

        AccessToken token  = tokenRepo.findByToken(tokenValue).orElseThrow();
        Folder      folder = folderRepo.findById(folderId).orElseThrow();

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