package com.vcms.studio.entity;

import jakarta.persistence.*;
import org.checkerframework.common.aliasing.qual.Unique;

import java.util.concurrent.ThreadLocalRandom;

@Entity
public class PhotographerProfile {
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

    @OneToOne
    @JoinColumn(name = "photographer_id" , nullable = false)
    private Photographer photographer;

    @Column(unique = true)
    private String userName;

    private String studioName;

    private String socialmediaUrl;

    private String profilePicture;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Photographer getPhotographer() {
        return photographer;
    }

    public void setPhotographer(Photographer photographer) {
        this.photographer = photographer;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getStudioName() {
        return studioName;
    }

    public void setStudioName(String studioName) {
        this.studioName = studioName;
    }

    public String getSocialmediaUrl() {
        return socialmediaUrl;
    }

    public void setSocialmediaUrl(String socialmediaUrl) {
        this.socialmediaUrl = socialmediaUrl;
    }

    public String getProfilePicture() {
        return profilePicture;
    }

    public void setProfilePicture(String profilePicture) {
        this.profilePicture = profilePicture;
    }
}
