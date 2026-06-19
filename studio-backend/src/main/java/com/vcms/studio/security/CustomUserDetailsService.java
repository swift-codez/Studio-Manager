package com.vcms.studio.security;

import com.vcms.studio.entity.GalleryGuest;
import com.vcms.studio.entity.Photographer;
import com.vcms.studio.repository.GalleryGuestRepository;
import com.vcms.studio.repository.PhotographerRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final PhotographerRepository photographerRepo;
    private final GalleryGuestRepository guestRepo;

    public CustomUserDetailsService(PhotographerRepository photographerRepo,
                                    GalleryGuestRepository guestRepo) {
        this.photographerRepo = photographerRepo;
        this.guestRepo        = guestRepo;
    }

    /**
     * Loads a photographer by username — used by Spring's AuthenticationManager
     * during the login credential check.
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Photographer photographer = photographerRepo
                .findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Photographer not found: " + username));

        return User.builder()
                .username(photographer.getUsername())
                .password(photographer.getPasswordHash())
                .roles("PHOTOGRAPHER")
                .build();
    }

    /**
     * Loads a photographer by their UUID (used by JWTFilter for PHOTOGRAPHER tokens).
     */
    public UserDetails loadPhotographerById(UUID id) {
        Photographer photographer = photographerRepo
                .findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("Photographer not found: " + id));

        return User.builder()
                .username(photographer.getUsername())
                .password(photographer.getPasswordHash())
                .roles("PHOTOGRAPHER")
                .build();
    }

    /**
     * Loads a gallery guest by their UUID (used by JWTFilter for GUEST tokens).
     */
    public UserDetails loadGuestById(UUID id) {
        GalleryGuest guest = guestRepo
                .findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("Guest not found: " + id));

        return User.builder()
                .username(guest.getId().toString())
                .password("")          // guests have no password — auth is OTP-only
                .roles("GUEST")
                .build();
    }
}
