package com.vcms.studio.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

@Entity
@Table(name = "photographer_profile",
        indexes = {
                @Index(name = "idx_photographer_profile_photographer_id", columnList = "photographer_id")
        }
)
public class PhotographerProfile {

    @Id
    @UuidGenerator
    @Column(updatable = false, nullable = false)
    private UUID id;

    @OneToOne
    @JoinColumn(name = "photographer_id", nullable = false)
    private Photographer photographer;

    @Column(unique = true)
    private String userName;

    private String studioName;

    private String socialmediaUrl;

    private String profilePicture;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Photographer getPhotographer() { return photographer; }
    public void setPhotographer(Photographer photographer) { this.photographer = photographer; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getStudioName() { return studioName; }
    public void setStudioName(String studioName) { this.studioName = studioName; }

    public String getSocialmediaUrl() { return socialmediaUrl; }
    public void setSocialmediaUrl(String socialmediaUrl) { this.socialmediaUrl = socialmediaUrl; }

    public String getProfilePicture() { return profilePicture; }
    public void setProfilePicture(String profilePicture) { this.profilePicture = profilePicture; }
}