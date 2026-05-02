package com.vcms.studio.controller;

import com.vcms.studio.entity.Client;
import com.vcms.studio.service.ClientService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "http://localhost:3000")
@RestController
@RequestMapping("/api/clients")
public class ClientController {

    private final ClientService service;

    public ClientController(ClientService service) {
        this.service = service;
    }

    // Photographer creates a client
    @PostMapping
    public Client createClient(
            @RequestBody Client client,
            Authentication auth
    ) {

        return service.createClient(
                client.getName(),
                auth.getName()
        );

    }

    // Return photographer clients (MAIN only)
    @GetMapping
    public List<Client> getClients(Authentication auth) {

        return service.getClients(
                auth.getName()
        );

    }
}