package by.bsu.n1jel.pc.assembler.security;

import by.bsu.n1jel.pc.assembler.repository.AppUserRepository;
import by.bsu.n1jel.pc.assembler.service.AccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component @RequiredArgsConstructor @Slf4j
public class AdminBootstrap implements ApplicationRunner {
    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    @Value("${app.admin.email:}") private String email;
    @Value("${app.admin.password:}") private String password;

    @Override @Transactional
    public void run(ApplicationArguments args) {
        users.findByEmail("bootstrap@local.invalid").filter(u -> !u.isEnabled()).ifPresent(admin -> {
            if (email.isBlank() || password.isBlank()) {
                log.warn("Administrator is disabled. Set ADMIN_EMAIL and ADMIN_PASSWORD to activate it.");
                return;
            }
            String normalized = AccountService.normalizeEmail(email);
            AccountService.validatePassword(password);
            if (users.existsByEmail(normalized)) throw new IllegalStateException("ADMIN_EMAIL is already registered");
            admin.setEmail(normalized);
            admin.setPasswordHash(passwords.encode(password));
            admin.setEnabled(true);
        });
    }
}
