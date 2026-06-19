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
import com.vcms.studio.repository.PhotographerRepository;

import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Collections;
import java.util.UUID;

@Primary
@Service
public class GoogleDriveService implements StorageService {

    @Value("${GOOGLE_CLIENT_ID}")
    private String clientId;

    @Value("${GOOGLE_CLIENT_SECRET}")
    private String clientSecret;

    private final GoogleDriveAccountRepository driveRepo;
    private final PhotographerRepository       photographerRepo;

    public GoogleDriveService(GoogleDriveAccountRepository driveRepo,
                              PhotographerRepository photographerRepo) {
        this.driveRepo        = driveRepo;
        this.photographerRepo = photographerRepo;
    }

    /**
     * Looks up the GoogleDriveAccount for whoever is currently authenticated.
     * auth.getName() returns the photographer's username (not email) since the
     * JWT filter sets up UserDetails with photographer.getUsername() as the principal.
     */
    private GoogleDriveAccount getAccountForCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        var photographer = photographerRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Photographer not found: " + username));
        return driveRepo.findByPhotographerId(photographer.getId())
                .orElseThrow(() -> new RuntimeException("Drive not connected for: " + username));
    }

    private GoogleDriveAccount getAccountForCurrentUserOrNull() {
        try {
            return getAccountForCurrentUser();
        } catch (RuntimeException e) {
            return null;
        }
    }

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
            GoogleDriveAccount account = getAccountForCurrentUser();

            String accessToken = account.getAccessToken();

            if (account.getExpiresAt() < System.currentTimeMillis()) {
                accessToken = refreshAccessToken(account);
            }

            return getDrive(accessToken);

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Drive connection failed");
        }
    }

    public Drive getDriveByEmail(String email) throws Exception {
        GoogleDriveAccount account =
                driveRepo.findByPhotographerEmail(email)
                        .orElseThrow(() -> new RuntimeException("Drive not connected"));

        String accessToken = account.getAccessToken();

        if (account.getExpiresAt() < System.currentTimeMillis()) {
            accessToken = refreshAccessToken(account);
        }

        return getDrive(accessToken);
    }

    public Drive getDriveByPhotographerId(java.util.UUID photographerId) throws Exception {
        GoogleDriveAccount account =
                driveRepo.findByPhotographerId(photographerId)
                        .orElseThrow(() -> new RuntimeException("Drive not connected"));

        String accessToken = account.getAccessToken();

        if (account.getExpiresAt() < System.currentTimeMillis()) {
            accessToken = refreshAccessToken(account);
        }

        return getDrive(accessToken);
    }

    @Override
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

    @Override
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

    @Override
    public String uploadOriginal(MultipartFile file, String driveFolderId) {
        try {
            GoogleDriveAccount account = getAccountForCurrentUser();

            String accessToken = account.getAccessToken();

            if (account.getExpiresAt() < System.currentTimeMillis()) {
                accessToken = refreshAccessToken(account);
            }

            Drive drive = getDrive(accessToken);

            File fileMeta = new File();
            fileMeta.setName(file.getOriginalFilename());
            fileMeta.setParents(Collections.singletonList(driveFolderId));

            InputStreamContent mediaContent = new InputStreamContent(
                    file.getContentType(),
                    file.getInputStream()
            );
            mediaContent.setLength(file.getSize());

            File uploaded = drive.files()
                    .create(fileMeta, mediaContent)
                    .setFields("id, webViewLink")
                    .setSupportsAllDrives(true)
                    .execute();

            System.out.println("UPLOADED FILE ID: " + uploaded.getId());
            System.out.println("VIEW LINK: " + uploaded.getWebViewLink());

            return uploaded.getId();

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Drive upload failed: " + e.getMessage());
        }
    }

    @Override
    public String uploadCompressed(MultipartFile file, String driveFolderId) {
        try {
            ByteArrayOutputStream compressedOutput = new ByteArrayOutputStream();

            Thumbnails.of(file.getInputStream())
                    .size(1280, 1280)
                    .outputQuality(0.1)
                    .outputFormat("jpg")
                    .toOutputStream(compressedOutput);

            byte[] compressedBytes = compressedOutput.toByteArray();

            InputStreamContent mediaContent = new InputStreamContent(
                    "image/jpeg",
                    new ByteArrayInputStream(compressedBytes)
            );
            mediaContent.setLength(compressedBytes.length);

            File fileMeta = new File();
            fileMeta.setName("compressed_" + file.getOriginalFilename());
            fileMeta.setParents(Collections.singletonList(driveFolderId));

            Drive drive = getDriveForCurrentUser();

            File uploaded = drive.files()
                    .create(fileMeta, mediaContent)
                    .setFields("id")
                    .execute();

            return uploaded.getId();

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Compressed upload failed");
        }
    }

    @Override
    public String findOrCreateFolder(String name, String parentId) {
        try {
            GoogleDriveAccount account = getAccountForCurrentUserOrNull();

            if (account == null) {
                throw new RuntimeException("DRIVE_NOT_CONNECTED");
            }

            String accessToken = account.getAccessToken();

            if (account.getExpiresAt() < System.currentTimeMillis()) {
                accessToken = refreshAccessToken(account);
            }

            Drive drive = getDrive(accessToken);

            String query;

            if (parentId != null) {
                query = "mimeType='application/vnd.google-apps.folder'"
                        + " and name='" + name + "'"
                        + " and '" + parentId + "' in parents"
                        + " and trashed=false";
            } else {
                query = "mimeType='application/vnd.google-apps.folder'"
                        + " and name='" + name + "'"
                        + " and trashed=false";
            }

            FileList result = drive.files()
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

            File folder = drive.files()
                    .create(metadata)
                    .setFields("id")
                    .execute();

            return folder.getId();

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Drive folder creation failed");
        }
    }

    @Override
    public String getOrCreateClientsFolder() {
        try {
            GoogleDriveAccount account = getAccountForCurrentUser();

            String accessToken = account.getAccessToken();

            if (account.getExpiresAt() < System.currentTimeMillis()) {
                accessToken = refreshAccessToken(account);
            }

            Drive drive = getDrive(accessToken);

            String rootId = account.getRootFolderId();

            String query = "mimeType='application/vnd.google-apps.folder'"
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
            e.printStackTrace();
            throw new RuntimeException("Failed to create Clients folder");
        }
    }

    @Override
    public void saveDriveAccount(GoogleDriveAccount account) {
        driveRepo.save(account);
    }

    @Override
    public boolean isDriveConnected(java.util.UUID photographerId) {
        return driveRepo.findByPhotographerId(photographerId).isPresent();
    }

    @Override
    public String uploadProfilePicture(MultipartFile file, UUID photographerId) {
        return "";
    }

    @Override
    public void deleteFile(String driveFileId) {
        try {
            GoogleDriveAccount account = getAccountForCurrentUserOrNull();

            if (account == null) {
                System.err.println("Drive not connected for current user, skipping Drive delete");
                return;
            }

            String accessToken = account.getAccessToken();
            if (account.getExpiresAt() < System.currentTimeMillis()) {
                accessToken = refreshAccessToken(account);
            }

            Drive drive = getDrive(accessToken);
            drive.files().delete(driveFileId).execute();
            System.out.println("Deleted from Drive: " + driveFileId);

        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Drive delete failed for: " + driveFileId + " — " + e.getMessage());
        }
    }

    private String refreshAccessToken(GoogleDriveAccount account) {
        try {
            RestTemplate restTemplate = new RestTemplate();

            String tokenUrl = "https://oauth2.googleapis.com/token";

            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("client_id", clientId);
            body.add("client_secret", clientSecret);
            body.add("refresh_token", account.getRefreshToken());
            body.add("grant_type", "refresh_token");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            HttpEntity<MultiValueMap<String, String>> request =
                    new HttpEntity<>(body, headers);

            ResponseEntity<String> response =
                    restTemplate.postForEntity(tokenUrl, request, String.class);

            ObjectMapper mapper = new ObjectMapper();
            JsonNode json = mapper.readTree(response.getBody());

            System.out.println("TOKEN RESPONSE: " + json);

            if (!json.has("access_token")) {
                throw new RuntimeException("Invalid refresh response: " + json);
            }

            String newAccessToken = json.get("access_token").asText();
            long expiresIn = json.get("expires_in").asLong();

            account.setAccessToken(newAccessToken);
            account.setExpiresAt(System.currentTimeMillis() + (expiresIn * 1000));

            driveRepo.save(account);

            return newAccessToken;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to refresh Google token");
        }
    }
}