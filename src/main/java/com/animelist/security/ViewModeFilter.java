package com.animelist.security;

import com.animelist.lib.Access;
import com.animelist.model.Role;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

/**
 * Takes rights away from an administrator for one request at a time. The rights kept in the
 * session stay as they are, and nobody can get more rights this way.
 */
public class ViewModeFilter extends OncePerRequestFilter {
    private static final RequestMatcher SWITCH =
            PathPatternRequestMatcher.withDefaults().matcher(ViewMode.PATH);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Authentication real = SecurityContextHolder.getContext().getAuthentication();
        HttpSession session = request.getSession(false);
        ViewMode mode = session == null ? null
                : (ViewMode) session.getAttribute(ViewMode.ATTRIBUTE);
        if (mode == null || real == null || !Access.isAdmin(real)
                || SWITCH.matches(request)) {
            chain.doFilter(request, response);
            return;
        }
        request.setAttribute(ViewMode.ATTRIBUTE, mode);
        SecurityContext reduced = SecurityContextHolder.createEmptyContext();
        reduced.setAuthentication(mode == ViewMode.GUEST
                ? token("", ViewMode.GUEST_AUTHORITY)
                : token(real.getName(), Role.RoleName.USER.name()));
        SecurityContextHolder.setContext(reduced);
        if (mode == ViewMode.GUEST && !HttpMethod.GET.matches(request.getMethod())
                && !isErrorPage(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(request, response);
    }

    /** Error pages must look the same way as the page that failed. */
    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    private boolean isErrorPage(HttpServletRequest request) {
        return request.getDispatcherType() == DispatcherType.ERROR;
    }

    private Authentication token(String name, String authority) {
        return UsernamePasswordAuthenticationToken.authenticated(
                name, null, AuthorityUtils.createAuthorityList(authority));
    }
}
