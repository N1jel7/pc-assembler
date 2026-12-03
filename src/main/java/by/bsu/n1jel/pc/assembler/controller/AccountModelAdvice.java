package by.bsu.n1jel.pc.assembler.controller;

import by.bsu.n1jel.pc.assembler.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@ControllerAdvice @RequiredArgsConstructor
public class AccountModelAdvice {
    private final CurrentUser current;
    @ModelAttribute("signedIn") public boolean signedIn() { return current.optional() != null; }
    @ModelAttribute("isAdmin") public boolean isAdmin() { return current.isAdmin(); }
    @ModelAttribute("currentUserId") public Long id() {
        var user = current.optional();
        return user == null ? null : user.getId();
    }
}
