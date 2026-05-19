package com.vcms.studio.service;

import com.vcms.studio.dto.*;
import com.vcms.studio.entity.Photographer;
import com.vcms.studio.entity.PhotographerProfile;
import com.vcms.studio.entity.RefreshToken;
import com.vcms.studio.repository.PhotographerRepository;
import com.vcms.studio.repository.ProfileRepository;
import com.vcms.studio.repository.RefreshTokenRepository;
import com.vcms.studio.security.JWTService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class AuthService {


    private final PhotographerRepository repo;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final ProfileRepository profileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JWTService jwtService;

//    @Autowired
//    private JWTService jwtService;

    public AuthService(
            PhotographerRepository repo,
            PasswordEncoder encoder,
            AuthenticationManager authManager,
            ProfileRepository profileRepository,
            RefreshTokenRepository refreshTokenRepository,
            JWTService jwtService) {
        this.repo = repo;
        this.encoder = encoder;
        this.authManager = authManager;
        this.profileRepository = profileRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
    }

    public Photographer signup(SignupRequest request) {

        Photographer p = new Photographer();
        p.setName(request.name);
        p.setEmail(request.email);
        p.setPasswordHash(encoder.encode(request.password));

        Photographer saved = repo.save(p);
        // 🔥 CREATE PROFILE HERE

        PhotographerProfile profile = new PhotographerProfile();
        profile.setPhotographer(saved);
        profileRepository.save(profile);

        return saved;
    }

    public ResponseEntity<?> login(LoginRequest request) {

        try {
            Authentication authentication = authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail(),
                            request.getPassword()
                    )
            );

            String accessToken = jwtService.generateToken(request.getEmail());
            String refreshToken = jwtService.generateRefreshToken(request.getEmail());

            Photographer photographer = repo.findByEmail(request.getEmail())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Save refresh token to database
            RefreshToken rt = new RefreshToken();
            rt.setPhotographer(photographer);
            rt.setToken(refreshToken);
            rt.setExpiresAt(LocalDateTime.now().plusDays(7));
            refreshTokenRepository.save(rt);

            return ResponseEntity.ok(
                    new LoginResponse(accessToken, refreshToken, photographer.getId())
            );

        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Wrong email or password"));
        }
    }

    public ResponseEntity<?> refreshToken(String refreshToken) {
        Optional<RefreshToken> rt = refreshTokenRepository.findByToken(refreshToken);

        if (rt.isEmpty() || rt.get().isExpired()) {
            return ResponseEntity.status(401).body("Invalid or expired refresh token");
        }

        String email = rt.get().getPhotographer().getEmail();
        String newAccessToken = jwtService.generateToken(email);

        Map<String, Object> response = new HashMap<>();
        response.put("accessToken", newAccessToken);

        return ResponseEntity.ok(response);
    }
}
