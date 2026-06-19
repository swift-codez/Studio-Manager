package com.vcms.studio.service;

import com.vcms.studio.entity.*;
import com.vcms.studio.enums.SelectionStatus;
import com.vcms.studio.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PhotoSelectionService {

    private final FolderRepository folderRepo;
    private final PhotoSelectionRepository selectionRepo;
    private final PhotoRepository photoRepo;
    private final AccessTokenRepository tokenRepo;
    private final EventRepository eventRepo;

    public PhotoSelectionService(
            FolderRepository folderRepo,
            PhotoSelectionRepository selectionRepo,
            PhotoRepository photoRepo,
            AccessTokenRepository tokenRepo,
            EventRepository eventRepo
    ) {
        this.folderRepo = folderRepo;
        this.selectionRepo = selectionRepo;
        this.photoRepo = photoRepo;
        this.tokenRepo = tokenRepo;
        this.eventRepo = eventRepo;
    }

    // Save or update selection
    public PhotoSelection saveSelection(UUID photoId,
                                        String tokenValue,
                                        SelectionStatus status) {

        AccessToken token =
                tokenRepo.findByToken(tokenValue)
                        .orElseThrow();

        Optional<PhotoSelection> existing =
                selectionRepo.findByPhotoIdAndTokenId(
                        photoId,
                        token.getId()
                );

        if (existing.isPresent()) {
            PhotoSelection sel = existing.get();
            sel.setStatus(status);
            return selectionRepo.save(sel);
        }

        Photo photo =
                photoRepo.findById(photoId).orElseThrow();

        PhotoSelection selection = new PhotoSelection();
        selection.setPhoto(photo);
        selection.setToken(token);
        selection.setStatus(status);

        return selectionRepo.save(selection);
    }

    // Photographer view selections by event
    public List<PhotoSelection> getSelectionsByEvent(UUID eventId) {

        Event event =
                eventRepo.findById(eventId)
                        .orElseThrow();

        return selectionRepo.findByTokenId(
                event.getId()
        );
    }

    // Finalize selection -> create new folder with selected photos
    @Transactional
    public Folder finalizeSelection(UUID folderId,
                                    String tokenValue) {

        AccessToken accessToken =
                tokenRepo.findByToken(tokenValue)
                        .orElseThrow();

        Folder originalFolder =
                folderRepo.findById(folderId)
                        .orElseThrow();

        // 1️⃣ Check if selected folder already exists
        // findByParentFolderId returns List; there should be at most one "-selected" child
        List<Folder> existingChildren = folderRepo.findByParentFolderId(originalFolder.getId());
        Folder selectedFolder = existingChildren.isEmpty() ? null : existingChildren.get(0);

        // 2️⃣ If not exists → create once
        if (selectedFolder == null) {

            selectedFolder = new Folder();
            selectedFolder.setName(
                    originalFolder.getName() + "-selected"
            );
            selectedFolder.setEvent(
                    originalFolder.getEvent()
            );

            // IMPORTANT
            selectedFolder.setParentFolder(originalFolder);

            selectedFolder = folderRepo.save(selectedFolder);
        }

        // 3️⃣ Clear old photos inside selected folder
        photoRepo.deleteByFolder_Id(selectedFolder.getId());

        // 4️⃣ Get all currently SELECTED photos
        List<PhotoSelection> selections =
                selectionRepo
                        .findByTokenIdAndStatusAndPhoto_Folder_Id(
                                accessToken.getId(),
                                SelectionStatus.SELECTED,
                                folderId
                        );

        // 5️⃣ Copy fresh selected photos
        for (PhotoSelection sel : selections) {

            Photo originalPhoto = sel.getPhoto();

            Photo copy = new Photo();
            copy.setFolder(selectedFolder);
            copy.setOriginalUrl(
                    originalPhoto.getOriginalUrl()
            );
            copy.setCompressedUrl(
                    originalPhoto.getCompressedUrl()
            );

            photoRepo.save(copy);
        }

        return selectedFolder;
    }


    public List<PhotoSelection> getSelectionsForFolder(UUID folderId,
                                                       String tokenValue) {

        AccessToken token =
                tokenRepo.findByToken(tokenValue)
                        .orElseThrow();

        return selectionRepo
                .findByTokenIdAndPhoto_Folder_Id(
                        token.getId(),
                        folderId
                );
    }

}
