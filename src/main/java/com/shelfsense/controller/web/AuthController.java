package com.shelfsense.controller.web;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.exception.BusinessRuleException;
import com.shelfsense.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

@org.springframework.stereotype.Controller
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @Value("${store.demo:false}")
    private boolean demo;

    @Value("${store.registration:false}")
    private boolean enabled;

    @GetMapping({"/login", "/register"})
    public String login(HttpServletRequest req, Model model) {
        boolean register = req.getRequestURI().equals("/register");
        require(!register || enabled, "Registration is disabled.");
        model.addAttribute("register", register);
        model.addAttribute("enabled", enabled);
        model.addAttribute("demo", demo);
        return "auth";
    }

    public record Registration(
            @NotBlank String fullName,
            @NotBlank @Email String email,
            @Size(min = 8, max = 72) @NotBlank String password) {}

    @PostMapping("/register")
    public String register(
            @Valid @ModelAttribute Registration request,
            BindingResult validation,
            HttpServletRequest req,
            Model model) {
        require(enabled, "Registration is disabled.");
        try {
            require(
                    !validation.hasErrors(),
                    "Enter a name, valid email and password with at least 8 characters.");
            auth.register(request.fullName, request.email, request.password);
            return "redirect:/login?registered";
        } catch (BusinessRuleException ex) {
            model.addAttribute("problem", ex.getMessage());
            return login(req, model);
        }
    }

    @RequestMapping("/access-denied")
    @ResponseStatus(org.springframework.http.HttpStatus.FORBIDDEN)
    public String denied(Model model) {
        model.addAttribute("status", 403);
        model.addAttribute("detail", "Your role does not have access to this area.");
        return "error";
    }
}
