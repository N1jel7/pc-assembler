package by.bsu.n1jel.pc.assembler.service;

import by.bsu.n1jel.pc.assembler.entity.AppUser;
import by.bsu.n1jel.pc.assembler.entity.enums.Role;
import by.bsu.n1jel.pc.assembler.exception.InvalidRequestException;
import by.bsu.n1jel.pc.assembler.repository.AppUserRepository;
import by.bsu.n1jel.pc.assembler.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service @RequiredArgsConstructor
public class AccountService {
    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    private final CurrentUser current;
    private final SessionRegistry sessions;
    private final by.bsu.n1jel.pc.assembler.dao.SearchDao searchDao;

    @PreAuthorize("hasRole('ADMIN')") @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<UserView> searchUsers(String query, Role role, String sort, int page) {
        return searchDao.searchUsers(query, role, sort, org.springframework.data.domain.PageRequest.of(Math.max(0, page - 1), 12)).map(UserView::from);
    }

    public static String normalizeEmail(String email) {
        String value = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (value.length() > 254 || !value.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
            throw new InvalidRequestException("Укажи корректный email");
        return value;
    }

    public static void validatePassword(String password) {
        if (password == null || password.length() < 10 || password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw  new InvalidRequestException("Пароль: минимум 10 символов и максимум 72 байта");
    }

    @Transactional
    public void register(String name, String email, String password, String confirmation) {
        String normalized = normalizeEmail(email);
        validatePassword(password);
        if (!password.equals(confirmation)) throw new InvalidRequestException("Пароли не совпадают");
        if (name == null || name.isBlank() || name.trim().length() > 100)
            throw new InvalidRequestException("Имя должно содержать от 1 до 100 символов");
        if (users.existsByEmail(normalized)) throw new InvalidRequestException("Этот email уже зарегистрирован");
        AppUser user = new AppUser();
        user.setEmail(normalized);
        user.setDisplayName(name.trim());
        user.setPasswordHash(passwords.encode(password));
        user.setRole(Role.USER);
        users.saveAndFlush(user);
    }

    @Transactional
    public void changePassword(String oldPassword, String password, String confirmation) {
        AppUser user = current.required();
        if (oldPassword == null || !passwords.matches(oldPassword, user.getPasswordHash()))
            throw new InvalidRequestException("Текущий пароль неверный");
        validatePassword(password);
        if (!password.equals(confirmation)) throw new InvalidRequestException("Пароли не совпадают");
        user.setPasswordHash(passwords.encode(password));
        users.save(user);
        expireAfterCommit(user.getEmail());
    }

    @PreAuthorize("hasRole('ADMIN')") @Transactional(readOnly = true)
    public List<UserView> listUsers() {
        return users.findAll().stream().map(UserView::from).toList();
    }

    @PreAuthorize("hasRole('ADMIN')") @Transactional
    public void changeRole(Long id, Role role) {
        List<AppUser> locked = users.lockUsers();
        AppUser user = locked.stream().filter(u -> u.getId().equals(id)).findFirst()
                .orElseThrow(() -> new InvalidRequestException("Пользователь не найден"));
        if (!user.isEnabled()) throw new InvalidRequestException("Учётная запись ещё не активирована");
        if (user.getRole() == Role.ADMIN && role != Role.ADMIN
                && locked.stream().filter(u -> u.isEnabled() && u.getRole() == Role.ADMIN).count() <= 1)
            throw new InvalidRequestException("Нельзя убрать роль у последнего администратора");
        if (user.getRole() != role) {
            user.setRole(role);
            expireAfterCommit(user.getEmail());
        }
    }

    private void expireAfterCommit(String email) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() {
                sessions.getAllPrincipals().stream().filter(p -> p instanceof UserDetails details
                        && details.getUsername().equals(email)).forEach(p -> sessions.getAllSessions(p, false)
                        .forEach(session -> session.expireNow()));
            }
        });
    }

    public record UserView(Long id, String displayName, String email, Role role, boolean enabled) {
        static UserView from(AppUser u) { return new UserView(u.getId(), u.getDisplayName(), u.getEmail(), u.getRole(), u.isEnabled()); }
    }
}
