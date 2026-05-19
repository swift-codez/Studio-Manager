package com.vcms.studio.controller;

import com.vcms.studio.enums.SelectionStatus;
import com.vcms.studio.service.PhotoSelectionService;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@CrossOrigin(origins = "http://localhost:3000")
@RestController
@RequestMapping("/api/selections")
public class PhotoSelectionController {

    private final PhotoSelectionService service;

    public PhotoSelectionController(PhotoSelectionService service) {
        this.service = service;
    }

    // Public (client) save selection
    @PostMapping
    public Object save(@RequestParam UUID photoId,
                       @RequestParam String token,
                       @RequestParam SelectionStatus status) {

        return service.saveSelection(photoId, token, status);
    }

    // Photographer view selections
    @GetMapping("/event/{eventId}")
    public Object get(@PathVariable UUID eventId) {
        return service.getSelectionsByEvent(eventId);
    }

    // Public finalize selection
    @PostMapping("/finalize/{folderId}/{token}")
    public Object finalizeSelection(@PathVariable UUID folderId,
                                    @PathVariable String token) {

        return service.finalizeSelection(folderId, token);
    }

    @GetMapping("/folder/{folderId}/{token}")
    public Object getSelectionsForFolder(@PathVariable UUID folderId,
                                         @PathVariable String token) {

        return service.getSelectionsForFolder(folderId, token);
    }

}
