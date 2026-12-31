package com.shelfsense.config;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.enums.Role;
import com.shelfsense.repository.UserRepository;
import com.shelfsense.service.AuthService;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("prod")
public class ProductionOwner implements CommandLineRunner {
    private final UserRepository user;
    private final AuthService auth;

    public ProductionOwner(UserRepository user, AuthService auth) {
        this.user = user;
        this.auth = auth;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (user.count() != 0) return;
        var email = System.getenv("STORE_OWNER_EMAIL");
        var password = System.getenv("STORE_OWNER_PASSWORD");
        if (email == null || password == null)
            throw new IllegalStateException(
                    "Set STORE_OWNER_EMAIL and STORE_OWNER_PASSWORD for the first production"
                        + " launch.");
        auth.create("Store Owner", email, password, Role.OWNER);
    }
}
