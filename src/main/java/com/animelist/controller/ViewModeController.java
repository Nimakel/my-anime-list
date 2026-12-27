package com.animelist.controller;

import com.animelist.security.ViewMode;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import java.net.URI;

@Controller
public class ViewModeController {
    /** Without a mode the administrator's own view comes back. */
    @PostMapping(ViewMode.PATH)
    public String change(@RequestParam(required = false) ViewMode mode, HttpSession session,
                         @RequestHeader(value = HttpHeaders.REFERER, required = false)
                         String page) {
        session.setAttribute(ViewMode.ATTRIBUTE, mode);
        return "redirect:" + samePage(page, mode);
    }

    /** Only the path is taken, so the address can't lead to another site. */
    private String samePage(String page, ViewMode mode) {
        try {
            URI uri = URI.create(page == null ? "/" : page);
            String path = uri.getRawPath();
            if (path == null || !path.matches("/[^/\\\\].*") || path.equals("/login")
                    || mode != null && path.startsWith("/admin")) {
                return "/";
            }
            return path + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery());
        } catch (IllegalArgumentException e) {
            return "/";
        }
    }
}
