package com.vcms.studio.service;

import com.google.api.services.drive.Drive;
import com.vcms.studio.entity.Photo;
import com.vcms.studio.repository.PhotoRepository;
import com.vcms.studio.security.JWTService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class ZipService {

    private static final Logger log = LoggerFactory.getLogger(ZipService.class);

    private final PhotoRepository photoRepo;
    private final GoogleDriveService googleDriveService;
    private final JWTService jwtService;

    public ZipService(PhotoRepository photoRepo,
                      GoogleDriveService googleDriveService,
                      JWTService jwtService) {
        this.photoRepo = photoRepo;
        this.googleDriveService = googleDriveService;
        this.jwtService = jwtService;
    }

    public void streamFolderAsZip(UUID folderId,
                                  String token,
                                  HttpServletResponse response) {
        try {
            UUID photographerId = UUID.fromString(jwtService.extractActorId(token));
            Drive drive = googleDriveService.getDriveByPhotographerId(photographerId);
            List<Photo> photos = photoRepo.findByFolderId(folderId);

            response.setContentType("application/zip");
            response.setHeader("Content-Disposition",
                    "attachment; filename=folder-" + folderId + ".zip");

            ZipOutputStream zos = new ZipOutputStream(response.getOutputStream());

            for (Photo photo : photos) {
                try {
                    InputStream inputStream = drive.files()
                            .get(photo.getOriginalUrl())
                            .executeMediaAsInputStream();

                    zos.putNextEntry(new ZipEntry("photo-" + photo.getId() + ".jpg"));

                    byte[] buffer = new byte[8192];
                    int len;
                    while ((len = inputStream.read(buffer)) > 0) {
                        zos.write(buffer, 0, len);
                    }

                    zos.closeEntry();
                    inputStream.close();

                } catch (Exception e) {
                    log.warn("Failed to add photo {} to ZIP — skipping. Reason: {}",
                            photo.getId(), e.getMessage());
                }
            }

            zos.finish();
            zos.close();

        } catch (Exception e) {
            log.error("ZIP download failed for folder {}", folderId, e);
            throw new RuntimeException("ZIP download failed: " + e.getMessage());
        }
    }
}
