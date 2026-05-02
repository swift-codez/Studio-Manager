package com.vcms.studio.controller;

import com.vcms.studio.entity.Event;
import com.vcms.studio.service.EventService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
@CrossOrigin(origins = "http://localhost:3000")
@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService service;

    public EventController(EventService service) {
        this.service = service;
    }

    @PostMapping
    public Event create(@RequestParam Long clientId,
                        @RequestParam String name) {

        return service.createEvent(clientId, name);
    }

    @GetMapping("/client/{clientId}")
    public List<Event> getByClient(@PathVariable Long clientId) {
        return service.getEvents(clientId);
    }
}
