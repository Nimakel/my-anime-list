package com.animelist.security;

import com.animelist.exception.NotFoundException;
import com.animelist.lib.Access;
import com.animelist.service.AnimeService;
import com.animelist.service.AuthorService;
import com.animelist.service.HeroService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.NumberUtils;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

/**
 * For everyone except administrators a hidden title, person or character does not exist:
 * neither its page nor anything that can be sent from it, such as a rating or a comment.
 */
@Component
@RequiredArgsConstructor
public class HiddenRecordInterceptor implements HandlerInterceptor {
    private final AnimeService animeService;
    private final AuthorService authorService;
    private final HeroService heroService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) {
        Authentication user = SecurityContextHolder.getContext().getAuthentication();
        Long id = Access.isAdmin(user) ? null : recordId(request);
        String pattern = String.valueOf(
                request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
        if (id != null && isHidden(pattern, id)) {
            throw new NotFoundException("The record is hidden: " + id + " at " + pattern);
        }
        return true;
    }

    /** Reads the number the same way as Spring does it for controllers, which also know "0x1F". */
    private Long recordId(HttpServletRequest request) {
        Map<?, ?> variables = (Map<?, ?>) request.getAttribute(
                HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (variables == null || !(variables.get("id") instanceof String id)) {
            return null;
        }
        try {
            return NumberUtils.parseNumber(id, Long.class);
        } catch (IllegalArgumentException e) {
            // The controller answers that the address is wrong.
            return null;
        }
    }

    private boolean isHidden(String pattern, Long id) {
        return pattern.startsWith("/anime/") ? animeService.isHidden(id)
                : pattern.startsWith("/people/") ? authorService.isHidden(id)
                : heroService.isHidden(id);
    }
}
