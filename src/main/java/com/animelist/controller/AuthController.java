package com.animelist.controller;

import com.animelist.dto.request.UserRequestDto;
import com.animelist.exception.InvalidInvitationException;
import com.animelist.exception.LoginTakenException;
import com.animelist.service.InvitationService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
public class AuthController {
    private final InvitationService invitationService;

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registrationForm(@RequestParam(defaultValue = "") String code, Model model) {
        if (!invitationService.isUsable(code)) {
            return "invitation-invalid";
        }
        model.addAttribute("code", code);
        model.addAttribute("form", new UserRequestDto());
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam(defaultValue = "") String code,
                           @Valid @ModelAttribute("form") UserRequestDto form,
                           BindingResult errors, Model model) {
        if (!errors.hasErrors()) {
            try {
                invitationService.register(code, form);
                return "redirect:/login?registered";
            } catch (InvalidInvitationException e) {
                return "invitation-invalid";
            } catch (LoginTakenException | DataIntegrityViolationException e) {
                errors.rejectValue("login", "taken", "Этот логин уже занят. Выберите другой.");
            }
        }
        model.addAttribute("code", code);
        return "register";
    }
}
