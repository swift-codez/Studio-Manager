package com.vcms.studio.service;

import com.vcms.studio.entity.GoogleDriveAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.net.URI;
import java.util.UUID;

@Service("b2StorageService")
public class B2StorageService implements StorageService {

    @Value("${b2.key.id}")
    private String keyId;

    @Value("${b2.application.key}")
    private String applicationKey;

    @Value("${b2.endpoint}")
    private String endpoint;

    @Value("${b2.bucket.name}")
    private String bucketName;

    @Value("${b2.base.url}")
    private String baseUrl;

    private S3Client getClient() {
        return S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(keyId, applicationKey)
                ))
                .region(Region.US_EAST_1)
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .chunkedEncodingEnabled(false)
                        .build())
                .build();
    }

    @Override
    public String uploadCompressed(MultipartFile file, String folderId) {
        try {
            // Browser already compressed this — just read the bytes and upload
            byte[] bytes = file.getBytes();

            String fileName = "compressed/" + UUID.randomUUID() + ".jpg";

            S3Client client = getClient();

            client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucketName)
                            .key(fileName)
                            .contentType("image/jpeg")
                            .contentLength((long) bytes.length)
                            .build(),
                    RequestBody.fromBytes(bytes)
            );

            return baseUrl + "/" + fileName;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("B2 upload failed: " + e.getMessage());
        }
    }

    // ---- Drive-only methods — not used by B2 ----

    @Override
    public String uploadOriginal(MultipartFile file, String folderId) {
        throw new UnsupportedOperationException("Use GoogleDriveService for originals");
    }

    @Override
    public String findOrCreateFolder(String name, String parentId) {
        throw new UnsupportedOperationException("Use GoogleDriveService for folders");
    }

    @Override
    public String getOrCreateClientsFolder() {
        throw new UnsupportedOperationException("Use GoogleDriveService for folders");
    }

    @Override
    public String createRootFolder(String accessToken) {
        throw new UnsupportedOperationException("Use GoogleDriveService for root folder");
    }

    @Override
    public void makeFolderPublic(Long folderId) {
        throw new UnsupportedOperationException("Use GoogleDriveService for permissions");
    }

    @Override
    public void saveDriveAccount(GoogleDriveAccount account) {
        throw new UnsupportedOperationException("Use GoogleDriveService for drive account");
    }

    @Override
    public boolean isDriveConnected(java.util.UUID photographerId) {
        throw new UnsupportedOperationException("Use GoogleDriveService for drive status");
    }

    //profile picture updates

    @Override
    public String uploadProfilePicture(MultipartFile file, UUID photographerId) {
        try {
            byte[] bytes = file.getBytes();

            String extension = "jpg";
            String original = file.getOriginalFilename();
            if (original != null && original.contains(".")) {
                extension = original.substring(original.lastIndexOf('.') + 1);
            }

            String fileName = "profile-pictures/" + photographerId + "/" + UUID.randomUUID() + "." + extension;

            S3Client client = getClient();

            client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucketName)
                            .key(fileName)
                            .contentType(file.getContentType())
                            .contentLength((long) bytes.length)
                            .build(),
                    RequestBody.fromBytes(bytes)
            );

            return baseUrl + "/" + fileName;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("B2 profile picture upload failed: " + e.getMessage());
        }
    }

    @Override
    public void deleteFile(String fileUrl) {
        try {
            if (fileUrl == null || fileUrl.isBlank()) return;

            // Strip baseUrl to get the B2 key
            // e.g. "https://your-base-url/profile-pictures/123/uuid.jpg" -> "profile-pictures/123/uuid.jpg"
            String key = fileUrl.replace(baseUrl + "/", "");

            S3Client client = getClient();

            client.deleteObject(
                    software.amazon.awssdk.services.s3.model.DeleteObjectRequest.builder()
                            .bucket(bucketName)
                            .key(key)
                            .build()
            );

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("B2 file deletion failed: " + e.getMessage());
        }
    }
}