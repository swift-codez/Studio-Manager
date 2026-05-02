package com.vcms.studio.controller;

import com.vcms.studio.dto.*;
import com.vcms.studio.entity.Photographer;
import com.vcms.studio.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "http://localhost:3000")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/signup")
    public Photographer signup(@RequestBody SignupRequest request) {
        return service.signup(request);
    }

    @PostMapping("/login")
    public String login(@RequestBody LoginRequest request) {

        return service.login(request);
    }

}
