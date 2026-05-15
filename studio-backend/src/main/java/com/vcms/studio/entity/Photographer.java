package com.vcms.studio.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

@Entity
@Table(name = "photographer")
public class Photographer {

    @Id
    private Long id;

    @PrePersist
    public void generateId() {
        if (this.id == null) {
            this.id = generateRandomId();
        }
    }

    private Long generateRandomId() {
        return ThreadLocalRandom.current().nextLong(10000L, 1000000L);
    }

    private String name;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "total_storage_bytes", nullable = false, columnDefinition = "bigint default 0")
    private Long totalStorageBytes = 0L;

    public Long getTotalStorageBytes() {
        return totalStorageBytes;
    }

    public void setTotalStorageBytes(Long totalStorageBytes) {
        this.totalStorageBytes = totalStorageBytes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    private LocalDateTime createdAt = LocalDateTime.now();
}