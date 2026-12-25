package com.techstore.userservice.config;

import com.techstore.userservice.entity.Role;
import com.techstore.userservice.entity.RoleName;
import com.techstore.userservice.entity.User;
import com.techstore.userservice.repository.RoleRepository;
import com.techstore.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Seeds the roles and demo users this service needs on a fresh database.
 * Registration fails without the ROLE_CUSTOMER row, so roles must exist
 * before the first user registers. Category/product seeding from the
 * monolith belongs to product-service and is not done here.
 *
 * Controlled by app.seed.enabled (APP_SEED_ENABLED). Set it to false
 * for a real deployment so the demo accounts are not created.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        Role customerRole = ensureRole(RoleName.ROLE_CUSTOMER);
        Role adminRole = ensureRole(RoleName.ROLE_ADMIN);

        ensureUser("Kasun Perera", "customer@techstore.lk", "+94 77 123 4567", "demo1234", Set.of(customerRole));
        ensureUser("TechStore Admin", "admin@techstore.lk", "+94 11 234 5678", "demo1234", Set.of(adminRole, customerRole));
    }

    private Role ensureRole(RoleName roleName) {
        return roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.save(Role.builder().name(roleName).build()));
    }

    private void ensureUser(String fullName, String email, String phone, String rawPassword, Set<Role> roles) {
        if (!userRepository.existsByEmailIgnoreCase(email)) {
            User user = User.builder()
                    .fullName(fullName)
                    .email(email)
                    .phone(phone)
                    .passwordHash(passwordEncoder.encode(rawPassword))
                    .roles(roles)
                    .enabled(true)
                    .build();
            userRepository.save(user);
            log.info("Seeded default user: {}", email);
        }
    }
}
