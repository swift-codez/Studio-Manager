package com.vcms.studio.controller;

import com.vcms.studio.dto.PublicClientRegisterDTO;
import com.vcms.studio.dto.PublicOtpRequestDTO;
import com.vcms.studio.dto.PublicPhotoDTO;
import com.vcms.studio.entity.*;
import com.vcms.studio.enums.ClientType;
import com.vcms.studio.repository.ClientRepository;
import com.vcms.studio.repository.FolderRepository;
import com.vcms.studio.service.AccessTokenService;
import com.vcms.studio.service.OtpService;
import com.vcms.studio.service.PhotoService;
import com.vcms.studio.service.PublicService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:5173"})
@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final ClientRepository      clientRepo;
    private final AccessTokenService    tokenService;
    private final FolderRepository      folderRepo;
    private final PhotoService          photoService;
    private final PublicService         publicService;
    private final OtpService            otpService;

    public PublicController(
            PhotoService       photoService,
            AccessTokenService tokenService,
            FolderRepository   folderRepo,
            ClientRepository   clientRepo,
            PublicService      publicService,
            OtpService         otpService
    ) {
        this.photoService   = photoService;
        this.tokenService   = tokenService;
        this.folderRepo     = folderRepo;
        this.clientRepo     = clientRepo;
        this.publicService  = publicService;
        this.otpService     = otpService;
    }

    // ── Access token lookup ──────────────────────────────────────────────────
    @GetMapping("/{token}")
    public AccessToken get(@PathVariable String token) {
        return tokenService.getByToken(token);
    }

    // ── Folders for a gallery token ──────────────────────────────────────────
    @GetMapping("/event/{token}/folders")
    public List<Folder> getFoldersByToken(@PathVariable String token) {
        AccessToken accessToken = tokenService.getByToken(token);
        return folderRepo.findByEventId(accessToken.getEvent().getId());
    }

    // ── Step 1: Send OTP to visitor's phone ──────────────────────────────────
    @PostMapping("/send-otp")
    public ResponseEntity<?> sendOtp(@RequestBody PublicOtpRequestDTO dto) {
        if (dto.phone == null || dto.phone.isBlank()) {
            return ResponseEntity.badRequest().body(error("Phone number is required."));
        }

        AccessToken accessToken;
        try {
            accessToken = tokenService.getByToken(dto.token);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error("Invalid gallery link."));
        }

        UUID eventId = accessToken.getEvent().getId();

        try {
            otpService.sendGuestAccessOtp(dto.phone, eventId);
            return ResponseEntity.ok(Map.of("message", "OTP sent."));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(error(e.getMessage()));
        }
    }

    // ── Step 2: Verify OTP + register visitor ────────────────────────────────
    @Transactional
    @PostMapping("/register")
    public ResponseEntity<?> registerClient(@RequestBody PublicClientRegisterDTO dto) {
        if (dto.name == null || dto.name.isBlank()) {
            return ResponseEntity.badRequest().body(error("Name is required."));
        }
        if (dto.phone == null || dto.phone.isBlank()) {
            return ResponseEntity.badRequest().body(error("Phone number is required."));
        }
        if (dto.otp == null || dto.otp.isBlank()) {
            return ResponseEntity.badRequest().body(error("OTP is required."));
        }

        AccessToken accessToken;
        try {
            accessToken = tokenService.getByToken(dto.token);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error("Invalid gallery link."));
        }

        UUID eventId = accessToken.getEvent().getId();

        // Verify OTP — throws IllegalStateException if wrong/expired/locked
        OtpVerification otp;
        try {
            otp = otpService.verifyGuestAccessOtp(dto.phone, dto.otp, eventId);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error(e.getMessage()));
        }

        // Save the visitor as a Client record
        Client client = new Client();
        client.setName(dto.name);
        client.setPhone(dto.phone);
        client.setPhotographer(accessToken.getEvent().getClient().getPhotographer());

        switch (accessToken.getAccessType()) {
            case CLIENT -> client.setClientType(ClientType.SELECTION);
            case FULL   -> client.setClientType(ClientType.FULL);
            case SELF   -> client.setClientType(ClientType.SELF);
        }

        clientRepo.save(client);

        // Consume OTP atomically with the save above
        otpService.consume(otp);

        return ResponseEntity.ok(Map.of("message", "Registered successfully."));
    }

    // ── Public folder photos ─────────────────────────────────────────────────
    @GetMapping("/folder/{token}/{folderId}")
    public List<PublicPhotoDTO> getPublicPhotos(
            @PathVariable String token,
            @PathVariable UUID folderId
    ) {
        return photoService.getPhotosForPublic(token, folderId);
    }

    // ── Photographer profile (for follow page) ───────────────────────────────
    @GetMapping("/profile/{token}")
    public PhotographerProfile getProfile(@PathVariable String token) {
        return publicService.getProfileByToken(token);
    }

    private Map<String, String> error(String msg) {
        return Map.of("error", msg);
    }
}
