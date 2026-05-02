package com.vcms.studio.service;

import com.vcms.studio.dto.*;
import com.vcms.studio.entity.Photographer;
import com.vcms.studio.repository.PhotographerRepository;
import com.vcms.studio.security.JWTService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {


    private final PhotographerRepository repo;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;

    @Autowired
    private JWTService jwtService;

    public AuthService(
            PhotographerRepository repo,
            PasswordEncoder encoder,
            AuthenticationManager authManager) {
        this.repo = repo;
        this.encoder = encoder;
        this.authManager = authManager;
    }

    public Photographer signup(SignupRequest request) {

        Photographer p = new Photographer();
        p.setName(request.name);
        p.setEmail(request.email);
        p.setPasswordHash(encoder.encode(request.password));

        return repo.save(p);
    }

    public String login(LoginRequest request) {
        Authentication authentication = authManager.authenticate(new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        if (authentication.isAuthenticated())
            return jwtService.generateToken(request.getEmail());

        return "fail";

    }

}
