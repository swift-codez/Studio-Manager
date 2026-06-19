package com.vcms.studio.service;

import com.vcms.studio.entity.*;
import com.vcms.studio.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class FolderService {

    private final FolderRepository folderRepo;
    private final EventRepository eventRepo;
    private final PhotoRepository photoRepo;
    private final PhotoService photoService;
    private final B2StorageService b2Service;
    private final GoogleDriveService driveService;
    private final PhotoSelectionRepository photoSelectionRepo;
    private final PhotographerRepository photographerRepo;

    public FolderService(FolderRepository folderRepo,
                         EventRepository eventRepo,
                         PhotoRepository photoRepo,
                         PhotoService photoService,
                         B2StorageService b2Service,
                         GoogleDriveService driveService,
                         PhotoSelectionRepository photoSelectionRepo,
                         PhotographerRepository photographerRepo) {
        this.folderRepo = folderRepo;
        this.eventRepo = eventRepo;
        this.photoRepo = photoRepo;
        this.photoService = photoService;
        this.b2Service = b2Service;
        this.driveService = driveService;
        this.photoSelectionRepo = photoSelectionRepo;
        this.photographerRepo = photographerRepo;
    }

    public Folder createFolder(UUID eventId, String name) {
        Event event = eventRepo.findById(eventId).orElseThrow();
        Folder folder = new Folder();
        folder.setName(name);
        folder.setEvent(event);
        return folderRepo.save(folder);
    }

    public Folder getFolderById(UUID folderId) {
        return folderRepo.findById(folderId)
                .orElseThrow(() -> new RuntimeException("Folder not found"));
    }

    public List<Folder> getFolders(UUID eventId) {

        return folderRepo.findByEventId(eventId);
    }

    @Transactional
    public void deleteFolder(UUID folderId) {
        // Null out parentFolder on ALL direct children — both in the DB AND in the
        // Hibernate first-level cache.  The old @Modifying JPQL UPDATE only wrote to
        // the DB; any Folder entity already loaded in this session still held an
        // in-memory reference to the parent.  When Hibernate 7 evicts the deleted
        // parent from the session, those in-memory references become "transient",
        // triggering TransientPropertyValueException on the next auto-flush.
        List<Folder> childFolders = folderRepo.findByParentFolderId(folderId);
        for (Folder child : childFolders) {
            child.setParentFolder(null);  // update in-session object immediately
        }
        if (!childFolders.isEmpty()) {
            folderRepo.saveAll(childFolders);  // persist null parentFolder to DB
        }

        Folder folder = folderRepo.findById(folderId).orElseThrow();
        Photographer photographer = folder.getEvent().getClient().getPhotographer();

        List<Photo> photos = photoRepo.findByFolderId(folderId);

        for (Photo photo : photos) {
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
                photographerRepo.decrementStorage(photographer.getId(), photo.getOriginalSize());
            }

            photoSelectionRepo.deleteByPhotoId(photo.getId());
            photoRepo.delete(photo);
        }

        // Delete folder row
        folderRepo.delete(folder);
    }
}