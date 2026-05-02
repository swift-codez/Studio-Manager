package com.vcms.studio.entity;

import com.vcms.studio.enums.ClientType;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

@Entity
@Table(name = "client")
public class Client {

    @Id
    private Long id;

    @ManyToOne
    @JoinColumn(name = "photographer_id", nullable = false)
    private Photographer photographer;

    private String name;

    @Enumerated(EnumType.STRING)
    private ClientType clientType;

    private String phone;

    private String email;

    private LocalDateTime createdAt = LocalDateTime.now();

    @PrePersist
    public void generateId() {
        if (this.id == null) {
            this.id = generateRandomId();
        }
    }

    private Long generateRandomId() {
        return ThreadLocalRandom.current().nextLong(10000L, 1000000L);
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public Photographer getPhotographer() { return photographer; }

    public void setPhotographer(Photographer photographer) { this.photographer = photographer; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public ClientType getClientType() {
        return clientType;
    }

    public void setClientType(ClientType clientType) {
        this.clientType = clientType;
    }

    public String getPhone() { return phone; }

    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }

    public void setEmail(String email) { this.email = email; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}