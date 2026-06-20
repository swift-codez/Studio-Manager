package com.vcms.studio.controller;

import com.vcms.studio.entity.Event;
import com.vcms.studio.service.EventService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService service;

    public EventController(EventService service) {
        this.service = service;
    }

    @PostMapping
    public Event create(@RequestParam UUID clientId,
                        @RequestParam String name) {

        return service.createEvent(clientId, name);
    }

    @GetMapping("/{id}")
    public Event getById(@PathVariable UUID id) {
        return service.getEventById(id);
    }

    @GetMapping("/client/{clientId}")
    public List<Event> getByClient(@PathVariable UUID clientId) {
        return service.getEvents(clientId);
    }

    @GetMapping("/client/{clientId}/paged")
    public Page<Event> getByClientPaged(
            @PathVariable UUID clientId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        PageRequest pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        return service.getEventsPaged(clientId, pageable);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEvent(@PathVariable UUID id) {
        service.deleteEvent(id);
        return ResponseEntity.noContent().build();
    }
}
