package com.vcms.studio.security;

import com.vcms.studio.entity.Photographer;
import com.vcms.studio.repository.PhotographerRepository;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final PhotographerRepository photographerRepository;

    public CustomUserDetailsService(PhotographerRepository photographerRepository) {
        this.photographerRepository = photographerRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        Photographer photographer = photographerRepository
                .findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        return User.builder()
                .username(photographer.getEmail())
                .password(photographer.getPasswordHash())
                .roles("PHOTOGRAPHER")
                .build();
    }
}
