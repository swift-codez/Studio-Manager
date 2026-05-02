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
    private final GoogleDriveService googleDriveService;

    public PhotoService(
            PhotoRepository photoRepo,
            FolderRepository folderRepo,
            GoogleDriveService googleDriveService
    ) {
        this.photoRepo = photoRepo;
        this.folderRepo = folderRepo;
        this.googleDriveService = googleDriveService;
    }

    //RETRY
    private String uploadWithRetry(UploadTask task) throws Exception {

        int retries = 3;

        for (int i = 0; i < retries; i++) {
            try {
                return task.run();
            } catch (Exception e) {

                if (i == retries - 1) throw e;

                System.out.println("Retrying upload... " + (i + 1));

                //wait before retry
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
    public void uploadPhotos(Long folderId, MultipartFile[] files) {

        Folder folder =
                folderRepo.findById(folderId)
                        .orElseThrow();

        Event event = folder.getEvent();
        Client client = event.getClient();

        // STEP 1: Ensure folder hierarchy
        String clientsFolderId =
                googleDriveService.getOrCreateClientsFolder();

        String clientFolderId =
                googleDriveService.findOrCreateDriveFolder(
                        client.getName(),
                        clientsFolderId
                );

        String eventFolderId =
                googleDriveService.findOrCreateDriveFolder(
                        event.getName(),
                        clientFolderId
                );

        // STEP 2: Create folder if not exists
        if (folder.getDriveFolderId() == null) {

            String driveFolderId =
                    googleDriveService.findOrCreateDriveFolder(
                            folder.getName(),
                            eventFolderId
                    );

            folder.setDriveFolderId(driveFolderId);
            folderRepo.save(folder);
        }

        String driveFolderId = folder.getDriveFolderId();

        if (driveFolderId == null) {
            throw new RuntimeException("Drive folder not initialized properly");
        }

        // STEP 3: Upload files safely
        for (MultipartFile file : files) {

            if (file.isEmpty()) continue;

            try {

                // Upload original (with retry)
                String originalFileId = uploadWithRetry(() ->
                        googleDriveService.uploadOriginal(file, driveFolderId)
                );

                // Upload compressed (with retry)
                String compressedFileId = uploadWithRetry(() ->
                        googleDriveService.uploadCompressed(file, driveFolderId)
                );

                // Save in DB
                Photo photo = new Photo();
                photo.setFolder(folder);
                photo.setOriginalUrl(originalFileId);
                photo.setCompressedUrl(compressedFileId);

                photoRepo.save(photo);

                //prevents Google rate limit
                Thread.sleep(500);

            } catch (Exception e) {
                System.out.println("FAILED FILE: " + file.getOriginalFilename());
                e.printStackTrace();
            }
        }
    }

    // INTERNAL PHOTOS
    public List<Photo> getPhotos(Long folderId) {
        return photoRepo.findByFolderId(folderId);
    }

    public Photo getPhotoById(Long id) {
        return photoRepo.findById(id).orElseThrow();
    }

    // PUBLIC PHOTOS
    public List<PublicPhotoDTO> getPhotosForPublic(String tokenValue, Long folderId) {

        AccessToken token =
                tokenRepo.findByToken(tokenValue)
                        .orElseThrow();

        Folder folder =
                folderRepo.findById(folderId)
                        .orElseThrow();

        if (!folder.getEvent().getId()
                .equals(token.getEvent().getId())) {
            throw new RuntimeException("Invalid folder access");
        }

        List<Photo> photos = photoRepo.findByFolderId(folderId);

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
}