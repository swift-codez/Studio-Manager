package com.vcms.studio.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vcms.studio.entity.GoogleDriveAccount;
import com.vcms.studio.entity.Photographer;
import com.vcms.studio.repository.GoogleDriveAccountRepository;
import com.vcms.studio.repository.PhotographerRepository;
import com.vcms.studio.service.GoogleDriveService;
import com.vcms.studio.security.JWTService;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/drive")
public class DriveController {

    private final GoogleDriveAccountRepository driveRepo;
    private final PhotographerRepository photographerRepo;
    private final GoogleDriveService googleDriveService;
    private final JWTService jwtService;

    public DriveController(
            GoogleDriveAccountRepository driveRepo,
            PhotographerRepository photographerRepo,
            GoogleDriveService googleDriveService,
            JWTService jwtService
    ) {
        this.driveRepo = driveRepo;
        this.photographerRepo = photographerRepo;
        this.googleDriveService = googleDriveService;
        this.jwtService = jwtService;
    }

    @Value("${google.client.id}")
    private String clientId;

    @Value("${google.client.secret}")
    private String clientSecret;

    @Value("${google.redirect.uri}")
    private String redirectUri;

    // -----------------------------
    // Step 1: Generate OAuth URL
    // -----------------------------
    @GetMapping("/connect")
    public void connect(@RequestParam String token,
                        HttpServletResponse response) throws IOException, IOException {

        String scope = "https://www.googleapis.com/auth/drive.file";

        String url = "https://accounts.google.com/o/oauth2/v2/auth"
                + "?client_id=" + clientId
                + "&redirect_uri=" + redirectUri
                + "&response_type=code"
                + "&scope=" + scope
                + "&access_type=offline"
                + "&prompt=consent"
                + "&state=" + token;

        response.sendRedirect(url);
    }

    // -----------------------------
    // Step 2: Google redirects here
    // -----------------------------
    @GetMapping("/callback")
    public ResponseEntity<Object> callback(
            @RequestParam String code,
            @RequestParam String state
    ) throws Exception {

        // state contains JWT token
        String token = state;

        String email = jwtService.extractUsername(token);

        RestTemplate restTemplate = new RestTemplate();

        String tokenUrl = "https://oauth2.googleapis.com/token";

        Map<String, String> body = new HashMap<>();
        body.put("code", code);
        body.put("client_id", clientId);
        body.put("client_secret", clientSecret);
        body.put("redirect_uri", redirectUri);
        body.put("grant_type", "authorization_code");

        ObjectMapper mapper = new ObjectMapper();

        String response = restTemplate.postForObject(
                tokenUrl,
                body,
                String.class
        );

        JsonNode json = mapper.readTree(response);

        String accessToken = json.get("access_token").asText();
        String refreshToken = json.get("refresh_token").asText();
        long expiresIn = json.get("expires_in").asLong();

        Photographer photographer =
                photographerRepo.findByEmail(email)
                        .orElseThrow();

        // Create root folder
        String rootFolderId =
                googleDriveService.createRootFolder(accessToken);

        // Save Drive account
        GoogleDriveAccount account = new GoogleDriveAccount();
        account.setAccessToken(accessToken);
        account.setRefreshToken(refreshToken);
        account.setRootFolderId(rootFolderId);
        account.setPhotographer(photographer);
        account.setExpiresAt(
                System.currentTimeMillis() + (expiresIn * 1000)
        );

        driveRepo.save(account);

        return ResponseEntity
                .status(302)
                .header("Location", "http://localhost:5173/drive-connected")
                .build();
    }

    // -----------------------------
    // Check if drive is connected
    // -----------------------------
    @GetMapping("/status")
    public Map<String, Object> driveStatus(
            @RequestHeader("Authorization") String authHeader
    ) {

        String token = authHeader.replace("Bearer ", "");

        String email = jwtService.extractUsername(token);

        GoogleDriveAccount account =
                driveRepo.findByPhotographerEmail(email)
                        .orElse(null);

        Map<String, Object> response = new HashMap<>();

        response.put("connected", account != null);

        return response;
    }
}