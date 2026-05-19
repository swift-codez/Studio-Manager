package com.vcms.studio.service;

import com.vcms.studio.entity.*;
import com.vcms.studio.repository.*;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.UUID;

@Service
public class FolderService {

    private final FolderRepository folderRepo;
    private final EventRepository eventRepo;

    public FolderService(FolderRepository folderRepo,
                         EventRepository eventRepo) {
        this.folderRepo = folderRepo;
        this.eventRepo = eventRepo;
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
}