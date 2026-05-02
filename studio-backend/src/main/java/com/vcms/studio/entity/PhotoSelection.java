package com.vcms.studio.entity;

import com.vcms.studio.enums.SelectionStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

@Entity
@Table(
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"photo_id","token_id"})
        }
)
public class PhotoSelection {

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
    private Photo photo;

    @ManyToOne
    private AccessToken token;

    @Enumerated(EnumType.STRING)
    private SelectionStatus status;

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public SelectionStatus getStatus() {
        return status;
    }

    public void setStatus(SelectionStatus status) {
        this.status = status;
    }

    public AccessToken getToken() {
        return token;
    }

    public void setToken(AccessToken token) {
        this.token = token;
    }

    public Photo getPhoto() {
        return photo;
    }

    public void setPhoto(Photo photo) {
        this.photo = photo;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    private LocalDateTime createdAt = LocalDateTime.now();
}
