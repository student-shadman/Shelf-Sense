package com.shelfsense.security;


import static com.shelfsense.util.Rules.*;

import com.shelfsense.repository.UserRepository;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class CustomUserDetailsService implements UserDetailsService {
    private final UserRepository user;

    public CustomUserDetailsService(UserRepository user) {
        this.user = user;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        var account =
                user.findByEmail(username.strip().toLowerCase(Locale.ROOT))
                        .orElseThrow(() -> new UsernameNotFoundException("Unknown account"));
        return org.springframework.security.core.userdetails.User.withUsername(account.email)
                .password(account.passwordHash)
                .roles(account.role.name())
                .disabled(!account.active)
                .build();
    }
}
