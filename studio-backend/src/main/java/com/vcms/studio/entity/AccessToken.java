package com.vcms.studio.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

import com.vcms.studio.enums.AccessType;


@Entity
@Table(name = "access_token")
public class AccessToken {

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

    @ManyToOne
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(unique = true, nullable = false)
    private String token;

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public AccessType getAccessType() {
        return accessType;
    }

    public void setAccessType(AccessType accessType) {
        this.accessType = accessType;
    }

    @Enumerated(EnumType.STRING)
    private AccessType accessType;


    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public Event getEvent() {
        return event;
    }

    public void setEvent(Event event) {
        this.event = event;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    private LocalDateTime createdAt = LocalDateTime.now();


}
