package by.bsu.n1jel.pc.assembler.security;

import by.bsu.n1jel.pc.assembler.entity.AppUser;
import by.bsu.n1jel.pc.assembler.entity.enums.Role;
import by.bsu.n1jel.pc.assembler.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CurrentUser {
    private final AppUserRepository users;

    public AppUser optional() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) return null;
        return users.findByEmail(auth.getName()).filter(AppUser::isEnabled).orElse(null);
    }

    public AppUser required() {
        AppUser user = optional();
        if (user == null) throw new AuthenticationCredentialsNotFoundException("Войдите в аккаунт");
        return user;
    }

    public boolean isAdmin() {
        AppUser user = optional();
        return user != null && user.getRole() == Role.ADMIN;
    }
}
