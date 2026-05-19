package com.vcms.studio.entity;

import com.vcms.studio.enums.SelectionStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"photo_id", "token_id"})
        },
        indexes = {
                @Index(name = "idx_photo_selection_photo_id", columnList = "photo_id"),
                @Index(name = "idx_photo_selection_token_id", columnList = "token_id")
        }
)
public class PhotoSelection {

    @Id
    @UuidGenerator
    @Column(updatable = false, nullable = false)
    private UUID id;

    @ManyToOne
    private Photo photo;

    @ManyToOne
    private AccessToken token;

    @Enumerated(EnumType.STRING)
    private SelectionStatus status;

    private LocalDateTime createdAt = LocalDateTime.now();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Photo getPhoto() { return photo; }
    public void setPhoto(Photo photo) { this.photo = photo; }

    public AccessToken getToken() { return token; }
    public void setToken(AccessToken token) { this.token = token; }

    public SelectionStatus getStatus() { return status; }
    public void setStatus(SelectionStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}