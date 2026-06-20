package com.vcms.studio.service;

import com.vcms.studio.entity.*;
import com.vcms.studio.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.UUID;

@Service
public class EventService {

    private final EventRepository eventRepo;
    private final ClientRepository clientRepo;
    private final FolderRepository folderRepo;
    private final FolderService folderService;
    private final AccessTokenRepository accessTokenRepo;

    public EventService(
            EventRepository eventRepo,
            ClientRepository clientRepo,
            FolderRepository folderRepo,
            FolderService folderService,
            AccessTokenRepository accessTokenRepo
    ) {
        this.eventRepo = eventRepo;
        this.clientRepo = clientRepo;
        this.folderRepo = folderRepo;
        this.folderService = folderService;
        this.accessTokenRepo = accessTokenRepo;
    }

    public Event createEvent(UUID clientId, String name) {
        Client client = clientRepo.findById(clientId).orElseThrow();
        Event event = new Event();
        event.setName(name);
        event.setClient(client);
        return eventRepo.save(event);
    }

    public Event getEventById(UUID eventId) {
        return eventRepo.findById(eventId).orElseThrow();
    }

    public List<Event> getEvents(UUID clientId) {
        return eventRepo.findByClientId(clientId);
    }

    public Page<Event> getEventsPaged(UUID clientId, Pageable pageable) {
        return eventRepo.findByClientId(clientId, pageable);
    }

    @Transactional
    public void deleteEvent(UUID eventId) {
        Event event = eventRepo.findById(eventId).orElseThrow();

        // Clear all parentFolder references in-memory BEFORE any deletion.
        // folderRepo.findByEventId loads all Folder entities into the Hibernate session.
        // If any folder B has parentFolder = A, and we delete A first, Hibernate 7
        // evicts A from the session immediately — leaving B.parentFolder pointing to a
        // "transient" entity, which triggers TransientPropertyValueException on the next
        // auto-flush.  Nulling them out here updates both the in-memory objects AND
        // (after saveAll's implicit merge) the DB rows, so every subsequent auto-flush
        // sees parentFolder = null everywhere.
        List<Folder> folders = folderRepo.findByEventId(eventId);
        boolean anyParent = folders.stream().anyMatch(f -> f.getParentFolder() != null);
        if (anyParent) {
            folders.forEach(f -> f.setParentFolder(null));
            folderRepo.saveAll(folders);
        }

        for (Folder folder : folders) {
            folderService.deleteFolder(folder.getId());
        }

        // Delete access tokens for this event
        accessTokenRepo.deleteByEventId(eventId);

        // Delete the event DB row
        eventRepo.delete(event);
    }
}