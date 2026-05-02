package com.vcms.studio.repository;

import com.vcms.studio.entity.Client;
import com.vcms.studio.enums.ClientType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClientRepository extends JpaRepository<Client, Long> {

    // used to prevent duplicate visitor registrations
    Client findByPhoneAndPhotographerId(
            String phone,
            Long photographerId
    );

    // used to fetch photographer-created clients only
    List<Client> findByPhotographerIdAndClientType(
            Long photographerId,
            ClientType clientType
    );

}