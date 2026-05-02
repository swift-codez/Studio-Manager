package com.vcms.studio.service;

import com.vcms.studio.entity.*;
import com.vcms.studio.repository.*;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class EventService {

    private final EventRepository eventRepo;
    private final ClientRepository clientRepo;

    public EventService(EventRepository eventRepo,
                        ClientRepository clientRepo) {
        this.eventRepo = eventRepo;
        this.clientRepo = clientRepo;
    }

    public Event createEvent(Long clientId, String name) {

        Client client =
                clientRepo.findById(clientId)
                        .orElseThrow();

        Event event = new Event();
        event.setName(name);
        event.setClient(client);

        return eventRepo.save(event);
    }

    public List<Event> getEvents(Long clientId) {
        return eventRepo.findByClientId(clientId);
    }
}
