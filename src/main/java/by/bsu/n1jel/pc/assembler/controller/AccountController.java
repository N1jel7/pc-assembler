package by.bsu.n1jel.pc.assembler.controller;

import by.bsu.n1jel.pc.assembler.entity.enums.Role;
import by.bsu.n1jel.pc.assembler.exception.InvalidRequestException;
import by.bsu.n1jel.pc.assembler.repository.BuildRepository;
import by.bsu.n1jel.pc.assembler.security.CurrentUser;
import by.bsu.n1jel.pc.assembler.service.AccountService;
import by.bsu.n1jel.pc.assembler.service.api.BuildService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import jakarta.servlet.http.*;

@Controller @RequiredArgsConstructor
public class AccountController {
    private final AccountService accounts;
    private final CurrentUser current;
    private final BuildService builds;

    @GetMapping("/login") public String login() { return "account/login"; }
    @GetMapping("/register") public String register() { return "account/register"; }

    @PostMapping("/register")
    public String register(@RequestParam String name, @RequestParam String email,
                           @RequestParam String password, @RequestParam String confirmation, Model model) {
        try {
            accounts.register(name, email, password, confirmation);
            return "redirect:/login?registered";
        } catch (InvalidRequestException | DataIntegrityViolationException ex) {
            model.addAttribute("formError", ex instanceof InvalidRequestException ? ex.getMessage() : "Этот email уже зарегистрирован");
            model.addAttribute("name", name);
            model.addAttribute("email", email);
            return "account/register";
        }
    }

    @GetMapping("/account")
    public String account(Model model) {
        model.addAttribute("profile", current.required());
        model.addAttribute("myBuilds", builds.getMyBuilds());
        return "account/profile";
    }

    @PostMapping("/account/password")
    public String password(@RequestParam String currentPassword, @RequestParam String password,
                           @RequestParam String confirmation, RedirectAttributes flash,
                           HttpServletRequest request, HttpServletResponse response) {
        try {
            accounts.changePassword(currentPassword, password, confirmation);
            new SecurityContextLogoutHandler().logout(request, response, null);
            return "redirect:/login?passwordChanged";
        } catch (InvalidRequestException ex) {
            flash.addFlashAttribute("formError", ex.getMessage());
            return "redirect:/account";
        }
    }

    @GetMapping("/admin/users")
    public String users(Model model) {
        model.addAttribute("users", accounts.listUsers());
        return "account/users";
    }

    @GetMapping("/admin/builds")
    public String allBuilds(Model model) {
        model.addAttribute("builds", builds.getAllBuilds());
        return "account/builds";
    }

    @PostMapping("/admin/users/{id}/role")
    public String role(@PathVariable Long id, @RequestParam Role role, RedirectAttributes flash) {
        try {
            accounts.changeRole(id, role);
            flash.addFlashAttribute("formSuccess", "Роль изменена. Пользователю потребуется войти заново.");
        } catch (InvalidRequestException ex) { flash.addFlashAttribute("formError", ex.getMessage()); }
        return "redirect:/admin/users";
    }
}
