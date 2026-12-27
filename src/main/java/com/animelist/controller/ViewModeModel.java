package com.animelist.controller;

import com.animelist.security.ViewMode;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestAttribute;

/**
 * Lets layout.html show the mode on every page.
 */
@ControllerAdvice
public class ViewModeModel {
    @ModelAttribute
    public void viewMode(@RequestAttribute(name = ViewMode.ATTRIBUTE, required = false)
                         ViewMode mode, Model model) {
        if (mode != null) {
            model.addAttribute("viewMode", mode);
        }
    }
}
