package com.vcms.studio.controller;

import com.vcms.studio.dto.PublicPhotoDTO;
import com.vcms.studio.entity.*;
import com.vcms.studio.enums.ClientType;
import com.vcms.studio.repository.AccessTokenRepository;
import com.vcms.studio.service.AccessTokenService;
import com.vcms.studio.repository.FolderRepository;

import com.vcms.studio.dto.PublicClientRegisterDTO;
import com.vcms.studio.repository.ClientRepository;

import com.vcms.studio.service.PhotoService;
import com.vcms.studio.service.PublicService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "http://localhost:3000")
@RestController
@RequestMapping("/api/public")
public class PublicController {
    private final AccessTokenRepository accessTokenRepository;
    private final ClientRepository clientRepo;
    private final AccessTokenService tokenService;
    private final FolderRepository folderRepo;
    private final PhotoService photoService;
    private final PublicService publicService;

    public PublicController(
            AccessTokenRepository accessTokenRepository,
            PhotoService photoService,
            AccessTokenService tokenService,
            FolderRepository folderRepo,
            ClientRepository clientRepo,
            PublicService publicService
    ) {
        this.tokenService = tokenService;
        this.folderRepo = folderRepo;
        this.clientRepo = clientRepo;
        this.photoService = photoService;
        this.accessTokenRepository = accessTokenRepository;
        this.publicService = publicService;
    }

    // Existing endpoint
    @GetMapping("/{token}")
    public AccessToken get(@PathVariable String token) {
        return tokenService.getByToken(token);
    }

    // ✅ NEW ENDPOINT
    @GetMapping("/event/{token}/folders")
    public List<Folder> getFoldersByToken(@PathVariable String token) {

        AccessToken accessToken =
                tokenService.getByToken(token);

        return folderRepo.findByEventId(
                accessToken.getEvent().getId()
        );
    }

    @PostMapping("/register")
    public Client registerClient(@RequestBody PublicClientRegisterDTO dto) {

        AccessToken accessToken = tokenService.getByToken(dto.token);

        Client client = new Client();

        client.setName(dto.name);
        client.setPhone(dto.phone);
        client.setEmail(dto.email);

        client.setPhotographer(
                accessToken.getEvent()
                        .getClient()
                        .getPhotographer()
        );

        // assign access type from token
        switch (accessToken.getAccessType()) {

            case CLIENT:
                client.setClientType(ClientType.SELECTION);
                break;

            case FULL:
                client.setClientType(ClientType.FULL);
                break;

            case SELF:
                client.setClientType(ClientType.SELF);
                break;

        }

        return clientRepo.save(client);
    }

    // -----------------------------
    // PUBLIC folder photos
    // -----------------------------
    @GetMapping("/folder/{token}/{folderId}")
    public List<PublicPhotoDTO> getPublicPhotos(
            @PathVariable String token,
            @PathVariable Long folderId
    ) {
        return photoService.getPhotosForPublic(token, folderId);
    }

    @GetMapping("/profile/{token}")

    public PhotographerProfile getProfile(@PathVariable String token) {

        return publicService.getProfileByToken(token);

    }

}

