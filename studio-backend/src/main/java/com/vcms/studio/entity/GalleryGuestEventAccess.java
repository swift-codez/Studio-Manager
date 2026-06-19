package com.vcms.studio.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "gallery_guest_event_access",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_guest_event", columnNames = {"guest_id", "event_id"})
        },
        indexes = {
                @Index(name = "idx_ggea_guest_id", columnList = "guest_id"),
                @Index(name = "idx_ggea_event_id", columnList = "event_id")
        }
)
public class GalleryGuestEventAccess {

    @Id
    @UuidGenerator
    @Column(updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "guest_id", nullable = false)
    private GalleryGuest guest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(name = "access_granted_at", nullable = false)
    private LocalDateTime accessGrantedAt = LocalDateTime.now();

    @Column(name = "last_accessed_at")
    private LocalDateTime lastAccessedAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public GalleryGuest getGuest() { return guest; }
    public void setGuest(GalleryGuest guest) { this.guest = guest; }

    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }

    public LocalDateTime getAccessGrantedAt() { return accessGrantedAt; }
    public void setAccessGrantedAt(LocalDateTime accessGrantedAt) { this.accessGrantedAt = accessGrantedAt; }

    public LocalDateTime getLastAccessedAt() { return lastAccessedAt; }
    public void setLastAccessedAt(LocalDateTime lastAccessedAt) { this.lastAccessedAt = lastAccessedAt; }
}
