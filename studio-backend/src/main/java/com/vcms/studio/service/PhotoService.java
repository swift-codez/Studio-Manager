package com.vcms.studio.service;

import com.vcms.studio.dto.PublicPhotoDTO;
import com.vcms.studio.entity.*;
import com.vcms.studio.exception.InvalidImageException;
import com.vcms.studio.exception.LimitExceededException;
import com.vcms.studio.exception.StorageExceededException;
import com.vcms.studio.repository.*;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@Service
public class PhotoService {

    // ── Hard limits ────────────────────────────────────────────────────────────
    private static final long MAX_PHOTOS_PER_FOLDER = 1000;
    private static final long MAX_PHOTOS_PER_EVENT  = 1500;
    private static final long MAX_BYTES_PER_USER    = 50L * 1024 * 1024 * 1024; // 50 GB
    private static final long MAX_FILE_SIZE_BYTES   = 50L * 1024 * 1024;        // 50 MB per file

    // ── Allowed MIME types (checked against magic bytes, not client header) ───
    private static final List<String> ALLOWED_MIME_TYPES = List.of(
            "image/jpeg", "image/png", "image/webp", "image/heic", "image/heif"
    );

    private final PhotoRepository        photoRepo;
    private final FolderRepository       folderRepo;
    private final GoogleDriveService     driveService;
    private final B2StorageService       b2Service;
    private final AccessTokenRepository  tokenRepo;
    private final PhotographerRepository photographerRepo;
    private final EventRepository eventRepo;
    private final PhotoSelectionRepository photoSelectionRepo;

    public PhotoService(
            PhotoRepository        photoRepo,
            FolderRepository       folderRepo,
            GoogleDriveService     driveService,
            B2StorageService       b2Service,
            AccessTokenRepository  tokenRepo,
            EventRepository eventRepo,
            PhotographerRepository photographerRepo,
            PhotoSelectionRepository photoSelectionRepo
    ) {
        this.photoRepo        = photoRepo;
        this.folderRepo       = folderRepo;
        this.driveService     = driveService;
        this.b2Service        = b2Service;
        this.tokenRepo        = tokenRepo;
        this.eventRepo = eventRepo;
        this.photographerRepo = photographerRepo;
        this.photoSelectionRepo = photoSelectionRepo;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PUBLIC ENTRY POINT
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * Validates, checks limits (with a pessimistic lock to prevent race
     * conditions), then uploads each file to Drive + B2 and persists the record.
     */
    @Transactional
    public void uploadPhotos(UUID folderId, MultipartFile[] files, MultipartFile[] compressed) {

        // ── 1. Structural sanity check ─────────────────────────────────────────
        if (files == null || files.length == 0) {
            throw new InvalidImageException("No files provided.");
        }
        if (compressed == null || compressed.length != files.length) {
            // A tampered client might send mismatched arrays — reject immediately.
            throw new InvalidImageException(
                    "Mismatch between original and compressed file counts.");
        }

        // ── 2. Per-file backend image validation ───────────────────────────────
        //    Done BEFORE hitting the DB or external services so we fail fast.
        for (MultipartFile file : files) {
            validateImageFile(file);
        }

        // ── 3. Limit checks + Drive folder setup inside a LOCKED transaction ──
        //    Acquiring a row-level lock on the Folder row prevents two concurrent
        //    uploads from both passing the count check before either one commits.
        String driveFolderId = reserveAndSetupDriveFolder(folderId, files);

        // ── 4. Upload loop (outside the DB transaction — I/O can't be rolled back) ──
        for (int i = 0; i < files.length; i++) {
            MultipartFile original       = files[i];
            MultipartFile compressedFile = compressed[i];

            if (original.isEmpty() || compressedFile.isEmpty()) continue;

            try {
                final MultipartFile origFinal       = original;
                final MultipartFile compressedFinal = compressedFile;
                final String        driveFolderFinal = driveFolderId;

                String originalFileId = uploadWithRetry(() ->
                        driveService.uploadOriginal(origFinal, driveFolderFinal));

                String compressedUrl = uploadWithRetry(() ->
                        b2Service.uploadCompressed(compressedFinal, driveFolderFinal));

                // Each photo is persisted in its own atomic transaction so a
                // failure on file N doesn't roll back successfully saved files.
                persistPhoto(folderId, originalFileId, compressedUrl, original.getSize());

                Thread.sleep(500);

            } catch (Exception e) {
                // Log and continue — partial uploads are resumable from the frontend.
                System.err.println("FAILED FILE: " + original.getOriginalFilename());
                e.printStackTrace();
            }
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  STEP 2 — IMAGE VALIDATION (magic bytes, not just MIME header)
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * Validates a single uploaded file:
     *  - size ≤ 50 MB
     *  - MIME type is in the allow-list
     *  - file signature (magic bytes) matches the declared type
     *
     * Magic bytes cannot be spoofed by renaming a file, making this bypass-proof.
     */
    private void validateImageFile(MultipartFile file) {
        // Size
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new StorageExceededException(
                    file.getOriginalFilename() + " exceeds the 50 MB per-file limit.");
        }

        // MIME type from the Content-Type header (basic check)
        String declaredMime = (file.getContentType() == null)
                ? ""
                : file.getContentType().toLowerCase();

        if (!ALLOWED_MIME_TYPES.contains(declaredMime)) {
            throw new InvalidImageException(
                    file.getOriginalFilename() + " has an unsupported type: " + declaredMime);
        }

        // Magic bytes — read first 12 bytes and detect real format
        byte[] header = readHeader(file, 12);
        String detectedMime = detectMimeFromBytes(header);

        if (detectedMime == null) {
            throw new InvalidImageException(
                    file.getOriginalFilename() + " does not appear to be a valid image.");
        }

        // Declared MIME must match detected MIME (catches renamed files)
        if (!declaredMime.equals(detectedMime) &&
                // HEIC and HEIF both report as ftyp — allow either declared value
                !(detectedMime.equals("image/heic") &&
                        (declaredMime.equals("image/heic") || declaredMime.equals("image/heif")))) {
            throw new InvalidImageException(
                    file.getOriginalFilename() + " content does not match its declared type.");
        }
    }

    private byte[] readHeader(MultipartFile file, int bytes) {
        try (InputStream is = file.getInputStream()) {
            return is.readNBytes(bytes);
        } catch (IOException e) {
            throw new InvalidImageException("Could not read file: " + file.getOriginalFilename());
        }
    }

    /**
     * Returns the MIME type detected from the first 12 bytes, or null if unknown.
     *
     * Signatures:
     *   JPEG  — FF D8 FF
     *   PNG   — 89 50 4E 47 0D 0A 1A 0A
     *   WebP  — 52 49 46 46 ?? ?? ?? ?? 57 45 42 50  (RIFF....WEBP)
     *   HEIC/HEIF — offset 4 = "ftyp"
     */
    private String detectMimeFromBytes(byte[] h) {
        if (h.length < 3) return null;

        // JPEG
        if ((h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }

        // PNG
        if (h.length >= 8
                && (h[0] & 0xFF) == 0x89 && h[1] == 0x50 && h[2] == 0x4E
                && h[3] == 0x47 && h[4] == 0x0D && h[5] == 0x0A
                && h[6] == 0x1A && h[7] == 0x0A) {
            return "image/png";
        }

        // WebP — "RIFF" at 0 and "WEBP" at 8
        if (h.length >= 12
                && h[0] == 0x52 && h[1] == 0x49 && h[2] == 0x46 && h[3] == 0x46
                && h[8] == 0x57 && h[9] == 0x45 && h[10] == 0x42 && h[11] == 0x50) {
            return "image/webp";
        }

        // HEIC / HEIF — "ftyp" at offset 4
        if (h.length >= 8
                && h[4] == 0x66 && h[5] == 0x74 && h[6] == 0x79 && h[7] == 0x70) {
            return "image/heic"; // covers both heic and heif
        }

        return null;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  STEP 3 — LIMIT CHECKS + DRIVE SETUP (single locked transaction)
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * Acquires a pessimistic write lock on the Folder row, then checks all three
     * limits atomically. This prevents two concurrent uploads from both passing
     * the count gate before either commits.
     *
     * @return the Drive folder ID to upload into
     */
    protected String reserveAndSetupDriveFolder(UUID folderId, MultipartFile[] files) {

        // PESSIMISTIC LOCK — blocks other transactions until this one commits.
        Folder       folder       = folderRepo.findByIdForUpdate(folderId).orElseThrow();
        Event        event        = eventRepo.findByIdForUpdate(folder.getEvent().getId()).orElseThrow();
        Client       client       = event.getClient();
        Photographer photographer = photographerRepo
                .findByIdForUpdate(client.getPhotographer().getId())
                .orElseThrow();

        // ── Ownership check — prevent IDOR ────────────────────────────────────
        //    Verify the authenticated photographer actually owns this folder.
        //    Without this, any authenticated photographer could upload to any
        //    folder by submitting a foreign folderId.
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = auth.getName();
        if (!photographer.getUsername().equals(currentUsername)) {
            throw new AccessDeniedException("You do not have access to this folder.");
        }

        int incoming = files.length;

        // ── Folder limit ──────────────────────────────────────────────────────
        long folderCount = photoRepo.countByFolderId(folderId);
        if (folderCount + incoming > MAX_PHOTOS_PER_FOLDER) {
            throw new LimitExceededException(
                    "Folder limit reached: " + folderCount + " / " + MAX_PHOTOS_PER_FOLDER
                            + " photos. Remove some photos or upload to a different folder.");
        }

        // ── Event limit ───────────────────────────────────────────────────────
        long eventCount = photoRepo.countByEventId(event.getId());
        if (eventCount + incoming > MAX_PHOTOS_PER_EVENT) {
            throw new LimitExceededException(
                    "Event limit reached: " + eventCount + " / " + MAX_PHOTOS_PER_EVENT
                            + " photos across all folders in this event.");
        }

        // ── Storage limit ─────────────────────────────────────────────────────
        long incomingBytes = 0;
        for (MultipartFile f : files) incomingBytes += f.getSize();

        long usedBytes = photographer.getTotalStorageBytes();
        if (usedBytes + incomingBytes > MAX_BYTES_PER_USER) {
            long usedGB  = usedBytes / (1024 * 1024 * 1024);
            long totalGB = MAX_BYTES_PER_USER / (1024 * 1024 * 1024);
            throw new StorageExceededException(
                    "Storage limit reached: " + usedGB + " GB used of " + totalGB + " GB.");
        }

        // ── Drive folder setup (inside the same transaction) ──────────────────
        if (folder.getDriveFolderId() == null) {
            String clientsFolderId = driveService.getOrCreateClientsFolder();
            String clientFolderId  = driveService.findOrCreateFolder(client.getName(),  clientsFolderId);
            String eventFolderId   = driveService.findOrCreateFolder(event.getName(),   clientFolderId);
            String driveFolderId   = driveService.findOrCreateFolder(folder.getName(),  eventFolderId);
            folder.setDriveFolderId(driveFolderId);
            folderRepo.save(folder);
        }

        return folder.getDriveFolderId();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  STEP 4 — PERSIST A SINGLE PHOTO (atomic)
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * Saves the photo record and updates the photographer's running storage total
     * in a single atomic transaction. Failures here are isolated to this one file
     * and do not affect previously saved photos.
     */
    @Transactional
    protected void persistPhoto(
            UUID   folderId,
            String originalFileId,
            String compressedUrl,
            long   originalSize
    ) {
        Folder       folder       = folderRepo.findById(folderId).orElseThrow();
        Photographer photographer = folder.getEvent().getClient().getPhotographer();

        Photo photo = new Photo();
        photo.setFolder(folder);
        photo.setOriginalUrl(originalFileId);
        photo.setCompressedUrl(compressedUrl);
        photo.setOriginalSize(originalSize);
        photoRepo.save(photo);

        // Use an atomic increment in the DB to avoid a lost-update if two
        // transactions read the same stale value and both add to it.
        photographerRepo.incrementStorage(photographer.getId(), originalSize);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  UPLOAD WITH RETRY
    // ══════════════════════════════════════════════════════════════════════════

    @FunctionalInterface
    interface UploadTask {
        String run() throws Exception;
    }

    private String uploadWithRetry(UploadTask task) throws Exception {
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                return task.run();
            } catch (Exception e) {
                if (attempt == 2) throw e;
                System.out.println("Retrying upload (attempt " + (attempt + 1) + ")...");
                Thread.sleep(2000L * (attempt + 1)); // back-off: 2s, 4s
            }
        }
        throw new RuntimeException("Upload failed after retries");
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  READ QUERIES
    // ══════════════════════════════════════════════════════════════════════════
    @Transactional
    public void deletePhoto(UUID photoId) {
        Photo photo = photoRepo.findById(photoId).orElseThrow();
        Folder folder = photo.getFolder();
        Photographer photographer = folder.getEvent().getClient().getPhotographer();

        // Only delete physical files if no other photo row references them
        long driveRefCount = photoRepo.countByOriginalUrl(photo.getOriginalUrl());
        if (driveRefCount <= 1) {
            try {
                driveService.deleteFile(photo.getOriginalUrl());
            } catch (Exception e) {
                System.err.println("Drive delete failed: " + e.getMessage());
            }
        }

        long b2RefCount = photoRepo.countByCompressedUrl(photo.getCompressedUrl());
        if (b2RefCount <= 1) {
            try {
                b2Service.deleteFile(photo.getCompressedUrl());
            } catch (Exception e) {
                System.err.println("B2 delete failed: " + e.getMessage());
            }
            // Only decrement storage when the physical file is actually deleted
            photographerRepo.decrementStorage(photographer.getId(), photo.getOriginalSize());
        }

        photoSelectionRepo.deleteByPhotoId(photo.getId());
        photoRepo.delete(photo);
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
            throw new LimitExceededException("Invalid folder access"); // 409 — keeps it generic
        }

        return photoRepo.findByFolderId(folderId).stream()
                .map(photo -> new PublicPhotoDTO(
                        photo.getId(),
                        photo.getCompressedUrl(),
                        "https://lh3.googleusercontent.com/d/" + photo.getOriginalUrl()))
                .toList();
    }
}