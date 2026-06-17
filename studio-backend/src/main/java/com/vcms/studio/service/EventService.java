package com.vcms.studio.service;

import com.vcms.studio.entity.*;
import com.vcms.studio.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    public List<Event> getEvents(UUID clientId) {
        return eventRepo.findByClientId(clientId);
    }

    @Transactional
    public void deleteEvent(UUID eventId) {
        Event event = eventRepo.findById(eventId).orElseThrow();

        // Delete all folders inside (each folder deletes its photos)
        List<Folder> folders = folderRepo.findByEventId(eventId);
        for (Folder folder : folders) {
            folderService.deleteFolder(folder.getId());
        }

        // Delete access tokens for this event
        accessTokenRepo.deleteByEventId(eventId);

        // Delete the event DB row
        eventRepo.delete(event);
    }
}