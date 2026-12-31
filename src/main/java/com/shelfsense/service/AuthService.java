package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.entity.User;
import com.shelfsense.enums.Role;
import com.shelfsense.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository user;
    private final PasswordEncoder encoder;
    private final AuditService audit;
    private final Clock clock;

    public AuthService(
            UserRepository user, PasswordEncoder encoder, AuditService audit, Clock clock) {
        this.user = user;
        this.encoder = encoder;
        this.audit = audit;
        this.clock = clock;
    }

    public User current(String email) {
        return found(user.findByEmail(email));
    }

    @Transactional
    public User register(String name, String email, String password) {
        return create(name, email, password, Role.CASHIER);
    }

    @Transactional
    public User create(String name, String email, String password, Role role) {
        return createAccount(name, email, password, role, null);
    }

    @Transactional
    public User addMember(String name, String email, String password, Role role, User actor) {
        require(actor.active && actor.role == Role.OWNER, "Owner access required.");
        return createAccount(name, email, password, role, actor.email);
    }

    private User createAccount(
            String name, String email, String password, Role role, String creator) {
        email = required(email).toLowerCase(Locale.ROOT);
        require(!user.existsByEmail(email), "This email is already registered.");
        require(
                password != null
                        && password.length() >= 8
                        && password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72,
                "Choose a password with at least 8 characters and up to 72 bytes.");
        User account =
                user.save(
                        new User(
                                required(name),
                                email,
                                encoder.encode(password),
                                role,
                                true,
                                clock.instant()));
        audit.log(creator == null ? email : creator, "ACCOUNT_CREATED", "User", account.id,
                creator == null ? role.name() : email + " • " + role.name());
        return account;
    }

    @Transactional
    public void change(Long id, Role role, boolean active, User actor) {
        require(!id.equals(actor.id), "You cannot change your own access.");
        var account = found(user.lockById(id));
        account.role = role;
        account.active = active;
        audit.log(
                actor.email,
                "ACCESS_CHANGED",
                "User",
                id,
                role + " • " + (active ? "Active" : "Disabled"));
    }
}
