package com.vcms.studio.service;

import com.vcms.studio.dto.*;
import com.vcms.studio.entity.Photographer;
import com.vcms.studio.entity.PhotographerProfile;
import com.vcms.studio.repository.PhotographerRepository;
import com.vcms.studio.repository.ProfileRepository;
import com.vcms.studio.security.JWTService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {


    private final PhotographerRepository repo;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final ProfileRepository profileRepository;

    @Autowired
    private JWTService jwtService;

    public AuthService(
            PhotographerRepository repo,
            PasswordEncoder encoder,
            AuthenticationManager authManager,
            ProfileRepository profileRepository) {
        this.repo = repo;
        this.encoder = encoder;
        this.authManager = authManager;
        this.profileRepository = profileRepository;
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

            String token = jwtService.generateToken(request.getEmail());

            Photographer photographer = repo.findByEmail(request.getEmail())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            return ResponseEntity.ok(
                    new LoginResponse(token, photographer.getId())
            );

        } catch (BadCredentialsException e) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Wrong email or password"));
        }
    }
}
