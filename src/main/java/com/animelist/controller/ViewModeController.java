package com.animelist.controller;

import com.animelist.lib.SamePage;
import com.animelist.security.ViewMode;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ViewModeController {
    /** Without a mode the administrator's own view comes back. */
    @PostMapping(ViewMode.PATH)
    public String change(@RequestParam(required = false) ViewMode mode, HttpSession session,
                         @RequestHeader(value = HttpHeaders.REFERER, required = false)
                         String page) {
        session.setAttribute(ViewMode.ATTRIBUTE, mode);
        String path = SamePage.from(page);
        return "redirect:" + (mode != null && path.startsWith("/admin") ? "/" : path);
    }
}
