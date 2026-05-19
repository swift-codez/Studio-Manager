package com.vcms.studio.repository;

import com.vcms.studio.entity.Client;
import com.vcms.studio.enums.ClientType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ClientRepository extends JpaRepository<Client, UUID> {

    // used to prevent duplicate visitor registrations
    Client findByPhoneAndPhotographerId(
            String phone,
            UUID photographerId
    );

    // used to fetch photographer-created clients only
    List<Client> findByPhotographerIdAndClientType(
            UUID photographerId,
            ClientType clientType
    );

}