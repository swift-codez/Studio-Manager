package com.vcms.studio.service;

import com.vcms.studio.entity.Client;
import com.vcms.studio.entity.Photographer;
import com.vcms.studio.enums.ClientType;
import com.vcms.studio.repository.ClientRepository;
import com.vcms.studio.repository.PhotographerRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ClientService {

    private final ClientRepository clientRepo;
    private final PhotographerRepository photographerRepo;

    public ClientService(
            ClientRepository clientRepo,
            PhotographerRepository photographerRepo
    ) {
        this.clientRepo = clientRepo;
        this.photographerRepo = photographerRepo;
    }

    // Photographer creates a MAIN client
    public Client createClient(String name, String username) {

        Photographer photographer =
                photographerRepo.findByUsername(username)
                        .orElseThrow();

        Client client = new Client();

        client.setName(name);
        client.setPhotographer(photographer);

        // IMPORTANT: photographer-created clients are MAIN
        client.setClientType(ClientType.MAIN);

        return clientRepo.save(client);
    }


    // Return only MAIN clients for dashboard
    public List<Client> getClients(String username) {

        Photographer photographer =
                photographerRepo.findByUsername(username)
                        .orElseThrow();

        return clientRepo.findByPhotographerIdAndClientType(
                photographer.getId(),
                ClientType.MAIN
        );
    }


    // Get single client
    public Client getClientById(UUID id) {

        return clientRepo.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Client not found")
                );
    }

}