package com.vcms.studio.service;

import com.google.api.services.drive.Drive;
import com.vcms.studio.entity.Photo;
import com.vcms.studio.repository.PhotoRepository;
import com.vcms.studio.security.JWTService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class ZipService {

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

            // GET PHOTOGRAPHER ID FROM TOKEN
            java.util.UUID photographerId = java.util.UUID.fromString(jwtService.extractActorId(token));

            // GET DRIVE USING PHOTOGRAPHER ID
            Drive drive = googleDriveService.getDriveByPhotographerId(photographerId);

            List<Photo> photos =
                    photoRepo.findByFolderId(folderId);

            response.setContentType("application/zip");
            response.setHeader(
                    "Content-Disposition",
                    "attachment; filename=folder-" + folderId + ".zip"
            );

            ZipOutputStream zos =
                    new ZipOutputStream(response.getOutputStream());

            for (Photo photo : photos) {

                try {

                    InputStream inputStream =
                            drive.files()
                                    .get(photo.getOriginalUrl()) // FILE ID
                                    .executeMediaAsInputStream();

                    String fileName = "photo-" + photo.getId() + ".jpg";

                    zos.putNextEntry(new ZipEntry(fileName));

                    byte[] buffer = new byte[4096];
                    int len;

                    while ((len = inputStream.read(buffer)) > 0) {
                        zos.write(buffer, 0, len);
                    }

                    zos.closeEntry();
                    inputStream.close();

                } catch (Exception e) {

                    System.out.println("❌ Failed file: " + photo.getId());
                }
            }

            zos.finish();
            zos.close();

        } catch (Exception e) {

            e.printStackTrace();
            throw new RuntimeException("ZIP download failed: " + e.getMessage());
        }
    }
}