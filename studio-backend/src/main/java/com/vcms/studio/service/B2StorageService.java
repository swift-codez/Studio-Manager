package com.vcms.studio.service;

import com.vcms.studio.entity.GoogleDriveAccount;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.ObjectCannedACL;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.util.UUID;

@Service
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
                        .chunkedEncodingEnabled(false)  // ← B2 doesn't support chunked encoding
                        .build())
                .build();
    }

    @Override
    public String uploadCompressed(MultipartFile file, String folderId) {
        try {
            // Compress image
            ByteArrayOutputStream output = new ByteArrayOutputStream();

            Thumbnails.of(file.getInputStream())
                    .size(1280, 1280)
                    .outputQuality(0.75)
                    .outputFormat("jpg")
                    .toOutputStream(output);

            byte[] bytes = output.toByteArray();

            // Unique file name
            String fileName = "compressed/" + UUID.randomUUID() + ".jpg";

            // Upload to B2
            S3Client client = getClient();

            client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucketName)
                            .key(fileName)
                            .contentType("image/jpeg")
                            .contentLength((long) bytes.length)  // ← add explicit content length
                            .build(),
                    RequestBody.fromBytes(bytes)
            );

            // Return full public URL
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
    public boolean isDriveConnected(String email) {
        throw new UnsupportedOperationException("Use GoogleDriveService for drive status");
    }
}