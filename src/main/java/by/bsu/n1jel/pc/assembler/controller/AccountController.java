package by.bsu.n1jel.pc.assembler.controller;

import by.bsu.n1jel.pc.assembler.entity.enums.Role;
import by.bsu.n1jel.pc.assembler.entity.enums.BuildStatus;
import by.bsu.n1jel.pc.assembler.entity.enums.BuildVisibility;
import by.bsu.n1jel.pc.assembler.dto.request.search.BuildFilterRequestDto;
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
    public String account(@ModelAttribute BuildFilterRequestDto buildFilter, @RequestParam(required = false) BuildStatus status,
                          @RequestParam(required = false) BuildVisibility visibility, @RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("profile", current.required());
        var result = builds.searchMyBuilds(buildFilter, status, visibility, page);
        model.addAttribute("buildFilter", buildFilter);
        model.addAttribute("myBuilds", result.getContent());
        model.addAttribute("status", status);
        model.addAttribute("visibility", visibility);
        paging(model, result);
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
    public String users(@RequestParam(defaultValue = "") String query, @RequestParam(required = false) Role role,
                        @RequestParam(defaultValue = "newest") String sort, @RequestParam(defaultValue = "1") int page, Model model) {
        var result = accounts.searchUsers(query, role, sort, page);
        model.addAttribute("users", result.getContent());
        model.addAttribute("role", role);
        paging(model, result);
        return "account/users";
    }

    @GetMapping("/admin/builds")
    public String allBuilds(@ModelAttribute BuildFilterRequestDto buildFilter, @RequestParam(required = false) BuildStatus status,
                           @RequestParam(required = false) BuildVisibility visibility, @RequestParam(defaultValue = "1") int page, Model model) {
        var result = builds.searchAllBuilds(buildFilter, status, visibility, page);
        model.addAttribute("builds", result.getContent());
        model.addAttribute("buildFilter", buildFilter);
        model.addAttribute("status", status);
        model.addAttribute("visibility", visibility);
        paging(model, result);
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

    private void paging(Model model, org.springframework.data.domain.Page<?> result) {
        model.addAttribute("currentPage", result.getNumber() + 1);
        model.addAttribute("totalPages", result.getTotalPages());
        model.addAttribute("totalElements", result.getTotalElements());
    }
}
