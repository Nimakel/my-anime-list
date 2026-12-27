package com.animelist.controller;

import com.animelist.dto.response.Appearance;
import com.animelist.service.AppearanceService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.thymeleaf.context.LazyContextVariable;
import java.security.Principal;
import lombok.RequiredArgsConstructor;

/**
 * What layout.html needs on every page. Lazy, because pictures and redirects don't need it.
 */
@RequiredArgsConstructor
@ControllerAdvice
public class AppearanceModel {
    private final AppearanceService appearanceService;

    @ModelAttribute
    public void appearance(Principal principal, HttpServletRequest request, Model model) {
        String login = principal == null ? "" : principal.getName();
        model.addAttribute("appearance", new LazyContextVariable<Appearance>() {
            @Override
            protected Appearance loadValue() {
                return appearanceService.get(login);
            }
        });
        model.addAttribute("currentPath", request.getRequestURI());
    }
}
