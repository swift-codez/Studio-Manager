package com.vcms.studio.controller;

import com.vcms.studio.entity.Folder;
import com.vcms.studio.service.FolderService;
import com.vcms.studio.service.ZipService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@CrossOrigin(origins = {"http://localhost:3000","http://localhost:5173"})
@RestController
@RequestMapping("/api/folders")
public class FolderController {

    @Autowired
    private ZipService zipService;
    private final FolderService service;

    public FolderController(FolderService service) {
        this.service = service;
    }

    @PostMapping
    public Folder create(@RequestParam Long eventId,
                         @RequestParam String name) {

        return service.createFolder(eventId, name);

    }

    @GetMapping("/event/{eventId}")
    public List<Folder> get(@PathVariable Long eventId) {
        return service.getFolders(eventId);
    }

    @GetMapping("/{folderId}")
    public Folder getById(@PathVariable Long folderId) {
        return service.getFolderById(folderId);
    }


    @GetMapping("/{folderId}/download-zip")
    public void downloadFolderZip(
            @PathVariable Long folderId,
            @RequestParam String token,
            HttpServletResponse response
    ) {

        zipService.streamFolderAsZip(folderId, token, response);
    }

}


