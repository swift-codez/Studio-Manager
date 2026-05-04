package com.vcms.studio.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.InputStreamContent;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;

import com.vcms.studio.entity.GoogleDriveAccount;
import com.vcms.studio.repository.GoogleDriveAccountRepository;

import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;

import java.io.ByteArrayInputStream;
import java.util.Collections;
import java.util.HashMap;
import java.io.ByteArrayOutputStream;

import java.util.List;
import java.util.Map;

@Service
@Primary
public class GoogleDriveService {
    @Value("${GOOGLE_CLIENT_ID}")
    private String clientId;

    @Value("${GOOGLE_CLIENT_SECRET}")
    private String clientSecret;

    @Autowired
    private GoogleDriveAccountRepository driveRepo;

    private Drive getDrive(String accessToken) throws Exception {

        return new Drive.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                request -> request.getHeaders()
                        .setAuthorization("Bearer " + accessToken)
        ).setApplicationName("VCMS").build();
    }

    public Drive getDriveForCurrentUser() {

        try {

            Authentication auth =
                    SecurityContextHolder
                            .getContext()
                            .getAuthentication();

            String email = auth.getName();

            GoogleDriveAccount account =
                    driveRepo.findByPhotographerEmail(email)
                            .orElseThrow();

            String accessToken = account.getAccessToken();

            // ✅ FIX: ALWAYS CHECK EXPIRY
            if (account.getExpiresAt() < System.currentTimeMillis()) {
                accessToken = refreshAccessToken(account);
            }

            return getDrive(accessToken);

        } catch (Exception e) {

            e.printStackTrace(); // IMPORTANT
            throw new RuntimeException("Drive connection failed");
        }
    }

    public Drive getDriveByEmail(String email) throws Exception {

        GoogleDriveAccount account =
                driveRepo.findByPhotographerEmail(email)
                        .orElseThrow(() ->
                                new RuntimeException("Drive not connected"));

        String accessToken = account.getAccessToken();

        if (account.getExpiresAt() < System.currentTimeMillis()) {
            accessToken = refreshAccessToken(account);
        }

        return getDrive(accessToken);
    }

    // Create root folder when photographer connects Drive
    public String createRootFolder(String accessToken) {

        try {

            Drive drive = getDrive(accessToken);

            File folderMetadata = new File();
            folderMetadata.setName("VCMS_STUDIO");
            folderMetadata.setMimeType("application/vnd.google-apps.folder");

            File folder = drive.files()
                    .create(folderMetadata)
                    .setFields("id")
                    .execute();

            return folder.getId();

        } catch (Exception e) {
            throw new RuntimeException("Failed to create Drive root folder");
        }
    }

    //MAKE THE FOLDER PUBLIC

    public void makeFolderPublic(Long folderId) {
        try {
            Drive drive = getDriveForCurrentUser();

            com.google.api.services.drive.model.Permission permission =
                    new com.google.api.services.drive.model.Permission()
                            .setType("anyone")
                            .setRole("reader");

            drive.permissions()
                    .create(String.valueOf(folderId), permission)
                    .execute();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Upload original image
    public String uploadOriginal(MultipartFile file, String driveFolderId) {

        try {

            Authentication auth =
                    SecurityContextHolder.getContext().getAuthentication();

            String email = auth.getName();

            GoogleDriveAccount account =
                    driveRepo.findByPhotographerEmail(email)
                            .orElseThrow(() -> new RuntimeException("Drive not connected"));

            String accessToken = account.getAccessToken();

            // ALWAYS REFRESH TOKEN IF EXPIRED
            if (account.getExpiresAt() < System.currentTimeMillis()) {
                accessToken = refreshAccessToken(account);
            }

            Drive drive = getDrive(accessToken);

            // FILE METADATA
            File fileMeta = new File();
            fileMeta.setName(file.getOriginalFilename());

            // IMPORTANT: set correct parent folder
            fileMeta.setParents(
                    Collections.singletonList(driveFolderId)
            );

            // MEDIA CONTENT
            InputStreamContent mediaContent =
                    new InputStreamContent(
                            file.getContentType(),
                            file.getInputStream()
                    );

            mediaContent.setLength(file.getSize());

            // UPLOAD FILE
            File uploaded =
                    drive.files()
                            .create(fileMeta, mediaContent)
                            .setFields("id, webViewLink")
                            .setSupportsAllDrives(true)   // ✅ IMPORTANT
                            .execute();

// MAKE FILE PUBLIC (FIXED)
//            com.google.api.services.drive.model.Permission permission =
//                    new com.google.api.services.drive.model.Permission();
//
//            permission.setType("anyone");
//            permission.setRole("reader");
//            permission.setAllowFileDiscovery(false); // ✅ VERY IMPORTANT
//
//            drive.permissions()
//                    .create(uploaded.getId(), permission)
//                    .setSupportsAllDrives(true)       // ✅ IMPORTANT
//                    .execute();

            // DEBUG (optional but useful)
            System.out.println("UPLOADED FILE ID: " + uploaded.getId());
            System.out.println("VIEW LINK: " + uploaded.getWebViewLink());

            return uploaded.getId();

        } catch (Exception e) {

            e.printStackTrace(); // 🔥 VERY IMPORTANT FOR DEBUGGING
            throw new RuntimeException("Drive upload failed: " + e.getMessage());
        }
    }

    // Upload compressed image
    public String uploadCompressed(MultipartFile file, String driveFolderId) {

        try {

            // STEP 1: Compress image
            ByteArrayOutputStream compressedOutput = new ByteArrayOutputStream();

            Thumbnails.of(file.getInputStream())
                    .size(1280, 1280)       // max width/height
                    .outputQuality(0.1)     // compression (0.0 - 1.0)
                    .outputFormat("jpg")    // force JPEG
                    .toOutputStream(compressedOutput);

            byte[] compressedBytes = compressedOutput.toByteArray();

            // STEP 2: Prepare Drive upload
            InputStreamContent mediaContent =
                    new InputStreamContent(
                            "image/jpeg",
                            new ByteArrayInputStream(compressedBytes)
                    );

            mediaContent.setLength(compressedBytes.length);

            // STEP 3: Upload to Drive
            File fileMeta = new File();
            fileMeta.setName("compressed_" + file.getOriginalFilename());
            fileMeta.setParents(Collections.singletonList(driveFolderId));

            Drive drive = getDriveForCurrentUser();

            File uploaded =
                    drive.files()
                            .create(fileMeta, mediaContent)
                            .setFields("id")
                            .execute();

            // STEP 4: Make public
//            com.google.api.services.drive.model.Permission permission =
//                    new com.google.api.services.drive.model.Permission()
//                            .setType("anyone")
//                            .setRole("reader");
//
//            drive.permissions()
//                    .create(uploaded.getId(), permission)
//                    .execute();

            return uploaded.getId();

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Compressed upload failed");
        }
    }

    public String findOrCreateDriveFolder(String name, String parentId) {

        try {

            Authentication auth =
                    SecurityContextHolder.getContext().getAuthentication();

            String email = auth.getName();

            GoogleDriveAccount account =
                    driveRepo.findByPhotographerEmail(email)
                            .orElse(null);

            if (account == null) {
                throw new RuntimeException("DRIVE_NOT_CONNECTED");
            }

            String accessToken = account.getAccessToken();

            // refresh token if expired
            if (account.getExpiresAt() < System.currentTimeMillis()) {
                accessToken = refreshAccessToken(account);
            }

            Drive drive = getDrive(accessToken);

            String query;

            if (parentId != null) {

                query =
                        "mimeType='application/vnd.google-apps.folder'"
                                + " and name='" + name + "'"
                                + " and '" + parentId + "' in parents"
                                + " and trashed=false";

            } else {

                query =
                        "mimeType='application/vnd.google-apps.folder'"
                                + " and name='" + name + "'"
                                + " and trashed=false";
            }

            FileList result =
                    drive.files()
                            .list()
                            .setQ(query)
                            .setFields("files(id,name)")
                            .execute();

            if (!result.getFiles().isEmpty()) {

                return result.getFiles().get(0).getId();

            }

            File metadata = new File();
            metadata.setName(name);
            metadata.setMimeType("application/vnd.google-apps.folder");

            if (parentId != null) {
                metadata.setParents(Collections.singletonList(parentId));
            }

            File folder =
                    drive.files()
                            .create(metadata)
                            .setFields("id")
                            .execute();

            return folder.getId();

        } catch (Exception e) {

            e.printStackTrace(); // IMPORTANT for debugging

            throw new RuntimeException("Drive folder creation failed");
        }
    }

    public String getOrCreateClientsFolder() {

        try {

            Authentication auth =
                    SecurityContextHolder.getContext().getAuthentication();

            String email = auth.getName();

            GoogleDriveAccount account =
                    driveRepo.findByPhotographerEmail(email)
                            .orElseThrow();

            String accessToken = account.getAccessToken();

            // ✅ FIX: refresh token
            if (account.getExpiresAt() < System.currentTimeMillis()) {
                accessToken = refreshAccessToken(account);
            }

            Drive drive = getDrive(accessToken);

            String rootId = account.getRootFolderId();

            // ✅ CHECK if already exists
            String query =
                    "mimeType='application/vnd.google-apps.folder'"
                            + " and name='Clients'"
                            + " and '" + rootId + "' in parents"
                            + " and trashed=false";

            FileList result = drive.files()
                    .list()
                    .setQ(query)
                    .setFields("files(id,name)")
                    .execute();

            if (!result.getFiles().isEmpty()) {
                return result.getFiles().get(0).getId();
            }

            // create if not exists
            File folderMeta = new File();
            folderMeta.setName("Clients");
            folderMeta.setMimeType("application/vnd.google-apps.folder");
            folderMeta.setParents(Collections.singletonList(rootId));

            File folder = drive.files()
                    .create(folderMeta)
                    .setFields("id")
                    .execute();

            return folder.getId();

        } catch (Exception e) {

            e.printStackTrace(); // 🔥 VERY IMPORTANT
            throw new RuntimeException("Failed to create Clients folder");
        }
    }

//    private String refreshAccessToken(GoogleDriveAccount account) {
//
//        try {
//
//            RestTemplate restTemplate = new RestTemplate();
//
//            String tokenUrl = "https://oauth2.googleapis.com/token";
//
//            Map<String, String> body = new HashMap<>();
//            body.put("client_id", clientId);
//            body.put("client_secret", clientSecret);
//            body.put("refresh_token", account.getRefreshToken());
//            body.put("grant_type", "refresh_token");
//
//            ObjectMapper mapper = new ObjectMapper();
//
//            String response =
//                    restTemplate.postForObject(tokenUrl, body, String.class);
//
//            JsonNode json = mapper.readTree(response);
//
//            String newAccessToken =
//                    json.get("access_token").asText();
//
//            long expiresIn =
//                    json.get("expires_in").asLong();
//
//            account.setAccessToken(newAccessToken);
//            account.setExpiresAt(
//                    System.currentTimeMillis() + (expiresIn * 1000)
//            );
//
//            driveRepo.save(account);
//
//            return newAccessToken;
//
//        } catch (Exception e) {
//
//            throw new RuntimeException("Failed to refresh Google token");
//        }
//    }

    private String refreshAccessToken(GoogleDriveAccount account) {

        try {

            RestTemplate restTemplate = new RestTemplate();

            String tokenUrl = "https://oauth2.googleapis.com/token";

            // ✅ IMPORTANT: use MultiValueMap (form data)
            org.springframework.util.MultiValueMap<String, String> body =
                    new org.springframework.util.LinkedMultiValueMap<>();

            body.add("client_id", clientId);
            body.add("client_secret", clientSecret);
            body.add("refresh_token", account.getRefreshToken());
            body.add("grant_type", "refresh_token");

            // ✅ IMPORTANT: set headers
            org.springframework.http.HttpHeaders headers =
                    new org.springframework.http.HttpHeaders();

            headers.setContentType(
                    org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED
            );

            org.springframework.http.HttpEntity<
                    org.springframework.util.MultiValueMap<String, String>
                    > request = new org.springframework.http.HttpEntity<>(body, headers);

            org.springframework.http.ResponseEntity<String> response =
                    restTemplate.postForEntity(tokenUrl, request, String.class);

            ObjectMapper mapper = new ObjectMapper();
            JsonNode json = mapper.readTree(response.getBody());

            // 🔥 DEBUG (VERY IMPORTANT)
            System.out.println("TOKEN RESPONSE: " + json);

            if (!json.has("access_token")) {
                throw new RuntimeException("Invalid refresh response: " + json);
            }

            String newAccessToken = json.get("access_token").asText();
            long expiresIn = json.get("expires_in").asLong();

            account.setAccessToken(newAccessToken);
            account.setExpiresAt(
                    System.currentTimeMillis() + (expiresIn * 1000)
            );

            driveRepo.save(account);

            return newAccessToken;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to refresh Google token");
        }
    }
}