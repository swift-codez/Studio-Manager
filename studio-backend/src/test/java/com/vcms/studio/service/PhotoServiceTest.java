package com.vcms.studio.service;

import com.vcms.studio.entity.*;
import com.vcms.studio.exception.InvalidImageException;
import com.vcms.studio.exception.LimitExceededException;
import com.vcms.studio.exception.StorageExceededException;
import com.vcms.studio.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatCode;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PhotoServiceTest {

    @Mock PhotoRepository        photoRepo;
    @Mock FolderRepository       folderRepo;
    @Mock GoogleDriveService     driveService;
    @Mock B2StorageService       b2Service;
    @Mock AccessTokenRepository  tokenRepo;
    @Mock PhotographerRepository photographerRepo;
    @Mock EventRepository        eventRepo;
    @Mock PhotoSelectionRepository photoSelectionRepo;

    PhotoService photoService;

    @BeforeEach
    void setUp() {
        photoService = new PhotoService(
                photoRepo, folderRepo, driveService, b2Service,
                tokenRepo, eventRepo, photographerRepo, photoSelectionRepo
        );
    }

    // ─── MIME / MAGIC BYTE VALIDATION ────────────────────────────────────────

    @Test
    void upload_noFiles_throws() {
        /*
         * WHY: Structural guard — prevents the upload pipeline from running
         * against empty input. A client bug or tampered request could send
         * an empty array; this must be caught before touching the DB.
         */
        assertThatThrownBy(() ->
                photoService.uploadPhotos(UUID.randomUUID(), new org.springframework.web.multipart.MultipartFile[0], new org.springframework.web.multipart.MultipartFile[0]))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("No files provided");
    }

    @Test
    void upload_mismatchedArrayLengths_throws() {
        /*
         * WHY: The backend receives both an original and a compressed version of
         * each photo. A tampered client could send different array sizes.
         * If not caught, the index loop would ArrayIndexOutOfBounds or silently
         * skip files — both are wrong.
         */
        var original   = new MockMultipartFile("f", "a.jpg", "image/jpeg", jpegBytes());
        var compressed = new MockMultipartFile("c", "b.jpg", "image/jpeg", jpegBytes());
        var extra      = new MockMultipartFile("c", "c.jpg", "image/jpeg", jpegBytes());

        assertThatThrownBy(() ->
                photoService.uploadPhotos(UUID.randomUUID(),
                        new org.springframework.web.multipart.MultipartFile[]{original},
                        new org.springframework.web.multipart.MultipartFile[]{compressed, extra}))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("Mismatch");
    }

    @Test
    void upload_fileTooLarge_throws() {
        /*
         * WHY: 50 MB per-file limit. Without this check a single upload could
         * consume gigabytes of bandwidth and storage. This is checked BEFORE
         * any DB or Drive call (fail fast).
         */
        byte[] bigContent = new byte[51 * 1024 * 1024]; // 51 MB
        var file = new MockMultipartFile("f", "big.jpg", "image/jpeg", bigContent);
        var comp = new MockMultipartFile("c", "big.jpg", "image/jpeg", jpegBytes());

        assertThatThrownBy(() ->
                photoService.uploadPhotos(UUID.randomUUID(),
                        new org.springframework.web.multipart.MultipartFile[]{file},
                        new org.springframework.web.multipart.MultipartFile[]{comp}))
                .isInstanceOf(StorageExceededException.class)
                .hasMessageContaining("50 MB");
    }

    @Test
    void upload_unsupportedMimeType_throws() {
        /*
         * WHY: Only JPEG/PNG/WebP/HEIC are allowed. A client could try to upload
         * a GIF or PDF with a valid Content-Type. This must be rejected before
         * any I/O happens.
         */
        var gif = new MockMultipartFile("f", "anim.gif", "image/gif", new byte[]{0x47, 0x49, 0x46});
        var comp = new MockMultipartFile("c", "anim.gif", "image/gif", jpegBytes());

        assertThatThrownBy(() ->
                photoService.uploadPhotos(UUID.randomUUID(),
                        new org.springframework.web.multipart.MultipartFile[]{gif},
                        new org.springframework.web.multipart.MultipartFile[]{comp}))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("unsupported type");
    }

    @Test
    void upload_pngMagicBytesButJpegMimeDeclared_throws() {
        /*
         * WHY: This is the core of the magic-byte validation — the file is renamed
         * to pretend it's JPEG but the actual bytes are PNG.
         * Without this check, attackers could bypass MIME filtering by renaming files.
         * This test is the proof that the magic-byte check actually does something.
         */
        byte[] pngBytes = {(byte)0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        var file = new MockMultipartFile("f", "fake.jpg", "image/jpeg", pngBytes); // PNG masquerading as JPEG
        var comp = new MockMultipartFile("c", "fake.jpg", "image/jpeg", jpegBytes());

        assertThatThrownBy(() ->
                photoService.uploadPhotos(UUID.randomUUID(),
                        new org.springframework.web.multipart.MultipartFile[]{file},
                        new org.springframework.web.multipart.MultipartFile[]{comp}))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("does not match");
    }

    @Test
    void upload_heicDeclaredAsHeif_passes() {
        /*
         * WHY: HEIC and HEIF share the same "ftyp" magic bytes and are functionally
         * identical. The code explicitly allows this cross-declaration.
         * This test documents that intentional design decision so a future refactor
         * doesn't accidentally break iPhone photo uploads.
         */
        byte[] heicBytes = new byte[12];
        heicBytes[4] = 0x66; heicBytes[5] = 0x74; heicBytes[6] = 0x79; heicBytes[7] = 0x70; // "ftyp"

        var file = new MockMultipartFile("f", "photo.heic", "image/heif", heicBytes); // heif declared, heic bytes
        var comp = new MockMultipartFile("c", "photo.heic", "image/heif", heicBytes);

        // Stub everything so the upload completes end-to-end without throwing.
        setAuthenticatedPhotographer("owner");
        Folder folder = stubFolder("owner");
        when(photoRepo.countByFolderId(any())).thenReturn(0L);
        when(photoRepo.countByEventId(any())).thenReturn(0L);
        when(driveService.uploadOriginal(any(), any())).thenReturn("drive-file-id");
        when(b2Service.uploadCompressed(any(), any())).thenReturn("b2-url");
        when(folderRepo.findById(any())).thenReturn(Optional.of(folder));

        // If HEIC/HEIF cross-declaration were incorrectly rejected, this would throw
        // InvalidImageException before reaching Drive — so completing without exception
        // proves the validation correctly allows it.
        assertThatCode(() ->
                photoService.uploadPhotos(folder.getId(),
                        new org.springframework.web.multipart.MultipartFile[]{file},
                        new org.springframework.web.multipart.MultipartFile[]{comp}))
                .doesNotThrowAnyException();
    }

    // ─── LIMIT CHECKS ────────────────────────────────────────────────────────

    @Test
    void upload_folderAtCapacity_throwsLimitExceeded() {
        /*
         * WHY: The folder cap (1,000 photos) is enforced with a pessimistic DB lock.
         * This test verifies that adding even 1 photo to a full folder is rejected.
         * This is the most important limit check — without it photographers could
         * unknowingly corrupt their organized folder structure.
         */
        setAuthenticatedPhotographer("owner");
        Folder folder = stubFolder("owner");
        when(photoRepo.countByFolderId(any())).thenReturn(1000L); // at cap

        var file = validJpeg("photo.jpg");
        var comp = validJpeg("photo.jpg");

        assertThatThrownBy(() ->
                photoService.uploadPhotos(folder.getId(),
                        new org.springframework.web.multipart.MultipartFile[]{file},
                        new org.springframework.web.multipart.MultipartFile[]{comp}))
                .isInstanceOf(LimitExceededException.class)
                .hasMessageContaining("Folder limit reached");
    }

    @Test
    void upload_eventAtCapacity_throwsLimitExceeded() {
        /*
         * WHY: The event cap (1,500 photos across all folders) prevents an event
         * from consuming unlimited storage even if individual folders are under limit.
         * This test ensures the cross-folder event total is enforced.
         */
        setAuthenticatedPhotographer("owner");
        Folder folder = stubFolder("owner");
        when(photoRepo.countByFolderId(any())).thenReturn(0L);
        when(photoRepo.countByEventId(any())).thenReturn(1500L); // event at cap

        var file = validJpeg("photo.jpg");
        var comp = validJpeg("photo.jpg");

        assertThatThrownBy(() ->
                photoService.uploadPhotos(folder.getId(),
                        new org.springframework.web.multipart.MultipartFile[]{file},
                        new org.springframework.web.multipart.MultipartFile[]{comp}))
                .isInstanceOf(LimitExceededException.class)
                .hasMessageContaining("Event limit reached");
    }

    @Test
    void upload_wrongPhotographer_throwsAccessDenied() {
        /*
         * WHY: IDOR (Insecure Direct Object Reference) prevention.
         * Without this check, any authenticated photographer could upload photos
         * to another photographer's folder by guessing a UUID.
         * This is a critical security test — it verifies ownership is enforced.
         */
        setAuthenticatedPhotographer("attacker");
        Folder folder = stubFolder("owner"); // folder belongs to "owner", not "attacker"

        when(photoRepo.countByFolderId(any())).thenReturn(0L);
        when(photoRepo.countByEventId(any())).thenReturn(0L);

        var file = validJpeg("photo.jpg");
        var comp = validJpeg("photo.jpg");

        assertThatThrownBy(() ->
                photoService.uploadPhotos(folder.getId(),
                        new org.springframework.web.multipart.MultipartFile[]{file},
                        new org.springframework.web.multipart.MultipartFile[]{comp}))
                .isInstanceOf(AccessDeniedException.class);
    }

    // ─── DELETE ──────────────────────────────────────────────────────────────

    @Test
    void deletePhoto_lastReference_deletesFromStorageAndDecrementsBytes() {
        /*
         * WHY: When a photo has no other row sharing its Drive/B2 URL, the physical
         * file should be deleted and storage counter decremented.
         * This is the normal delete path — verifies storage accounting stays accurate.
         */
        Photo photo = stubPhoto(1024L);
        when(photoRepo.findById(any())).thenReturn(Optional.of(photo));
        when(photoRepo.countByOriginalUrl(any())).thenReturn(1L);  // only this row
        when(photoRepo.countByCompressedUrl(any())).thenReturn(1L); // only this row

        photoService.deletePhoto(photo.getId());

        verify(driveService).deleteFile(photo.getOriginalUrl());
        verify(b2Service).deleteFile(photo.getCompressedUrl());
        verify(photographerRepo).decrementStorage(any(), eq(1024L));
        verify(photoRepo).delete(photo);
    }

    @Test
    void deletePhoto_sharedUrl_doesNotDeletePhysicalFileOrDecrementStorage() {
        /*
         * WHY: When a photo is finalized (copied to a -selected folder), both the
         * original and the copy share the same Drive file ID. Deleting the original
         * row must NOT delete the Drive file or decrement storage — the copy still
         * needs it. This test prevents silent data loss on the -selected folder.
         */
        Photo photo = stubPhoto(2048L);
        when(photoRepo.findById(any())).thenReturn(Optional.of(photo));
        when(photoRepo.countByOriginalUrl(any())).thenReturn(2L);   // another row shares it
        when(photoRepo.countByCompressedUrl(any())).thenReturn(2L); // another row shares it

        photoService.deletePhoto(photo.getId());

        verify(driveService, never()).deleteFile(any());
        verify(b2Service, never()).deleteFile(any());
        verify(photographerRepo, never()).decrementStorage(any(), anyLong());
        verify(photoRepo).delete(photo); // DB row is still deleted
    }

    // ─── HELPERS ─────────────────────────────────────────────────────────────

    private void setAuthenticatedPhotographer(String username) {
        var auth = new UsernamePasswordAuthenticationToken(
                username, null, List.of(new SimpleGrantedAuthority("ROLE_PHOTOGRAPHER")));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private Folder stubFolder(String ownerUsername) {
        Photographer photographer = mock(Photographer.class);
        when(photographer.getUsername()).thenReturn(ownerUsername);
        when(photographer.getId()).thenReturn(UUID.randomUUID());
        when(photographer.getTotalStorageBytes()).thenReturn(0L);

        Client client = mock(Client.class);
        when(client.getPhotographer()).thenReturn(photographer);
        when(client.getName()).thenReturn("Test Client");

        Event event = mock(Event.class);
        when(event.getId()).thenReturn(UUID.randomUUID());
        when(event.getClient()).thenReturn(client);
        when(event.getName()).thenReturn("Test Event");

        Folder folder = mock(Folder.class);
        when(folder.getId()).thenReturn(UUID.randomUUID());
        when(folder.getEvent()).thenReturn(event);
        when(folder.getDriveFolderId()).thenReturn("drive-folder-id");
        when(folder.getName()).thenReturn("Test Folder");

        when(folderRepo.findByIdForUpdate(any())).thenReturn(Optional.of(folder));
        when(eventRepo.findByIdForUpdate(any())).thenReturn(Optional.of(event));
        when(photographerRepo.findByIdForUpdate(any())).thenReturn(Optional.of(photographer));

        return folder;
    }

    private Photo stubPhoto(long size) {
        Photographer photographer = mock(Photographer.class);
        when(photographer.getId()).thenReturn(UUID.randomUUID());

        Client client = mock(Client.class);
        when(client.getPhotographer()).thenReturn(photographer);

        Event event = mock(Event.class);
        when(event.getClient()).thenReturn(client);

        Folder folder = mock(Folder.class);
        when(folder.getEvent()).thenReturn(event);

        Photo photo = new Photo();
        photo.setId(UUID.randomUUID());
        photo.setFolder(folder);
        photo.setOriginalUrl("drive-file-id-123");
        photo.setCompressedUrl("b2-url-123");
        photo.setOriginalSize(size);
        return photo;
    }

    /** Minimal valid JPEG magic bytes (FF D8 FF) padded to 12 bytes */
    private byte[] jpegBytes() {
        return new byte[]{(byte)0xFF, (byte)0xD8, (byte)0xFF, 0, 0, 0, 0, 0, 0, 0, 0, 0};
    }

    private MockMultipartFile validJpeg(String name) {
        return new MockMultipartFile("f", name, "image/jpeg", jpegBytes());
    }
}
