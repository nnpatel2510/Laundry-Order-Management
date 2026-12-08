package com.nishantpatel.laundry.config;

import com.nishantpatel.laundry.domain.UserAccount;
import com.nishantpatel.laundry.repo.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates a local administrator account when one does not exist yet. */
@Component
public class DemoAdminSeeder implements ApplicationRunner {

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public DemoAdminSeeder(
            UserAccountRepository users,
            PasswordEncoder passwordEncoder,
            @Value("${app.demo.admin-email}") String adminEmail,
            @Value("${app.demo.admin-password}") String adminPassword) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.existsByEmailIgnoreCase(adminEmail)) {
            return;
        }

        UserAccount admin = new UserAccount(
                "Laundry Administrator",
                adminEmail,
                null,
                passwordEncoder.encode(adminPassword),
                "ADMIN");

        users.save(admin);
    }
}
