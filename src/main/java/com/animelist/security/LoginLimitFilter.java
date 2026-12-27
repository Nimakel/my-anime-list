package com.animelist.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.HexFormat;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;

/** Stops attempts to sign in before the password is checked if there were too many of them. */
@RequiredArgsConstructor
public class LoginLimitFilter extends OncePerRequestFilter {
    /** Cloudflare puts the address of the visitor here, all requests of the link come from the tunnel. */
    static final String VISITOR_ADDRESS = "CF-Connecting-IP";
    private static final RequestMatcher LOGIN =
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/login");
    /** Only literal addresses, so that nothing is ever looked up in DNS. */
    private static final Pattern IPV6 = Pattern.compile("[0-9a-fA-F]*:[0-9a-fA-F:.]{1,44}");
    private static final int NETWORK_BYTES = 8;
    private static final int MAX_ADDRESS_LENGTH = 45;
    private final LoginAttempts attempts;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (LOGIN.matches(request)
                && !attempts.start(request.getParameter("username"), address(request))) {
            response.sendRedirect(request.getContextPath() + "/login?wait");
            return;
        }
        chain.doFilter(request, response);
    }

    /** Forgets the mistakes made before the right password. */
    public SavedRequestAwareAuthenticationSuccessHandler successHandler() {
        return new SavedRequestAwareAuthenticationSuccessHandler() {
            @Override
            public void onAuthenticationSuccess(HttpServletRequest request,
                                                HttpServletResponse response,
                                                Authentication authentication)
                    throws ServletException, IOException {
                attempts.succeed(request.getParameter("username"), address(request));
                super.onAuthenticationSuccess(request, response, authentication);
            }
        };
    }

    static String address(HttpServletRequest request) {
        String visitor = request.getHeader(VISITOR_ADDRESS);
        String address = visitor == null ? request.getRemoteAddr() : visitor.strip();
        if (!IPV6.matcher(address).matches()) {
            return address.substring(0, Math.min(address.length(), MAX_ADDRESS_LENGTH));
        }
        try {
            // One home gets a whole IPv6 network, so its first half stands for the visitor.
            byte[] bytes = InetAddress.getByName(address).getAddress();
            return HexFormat.of().formatHex(bytes, 0, Math.min(bytes.length, NETWORK_BYTES));
        } catch (UnknownHostException e) {
            return address;
        }
    }
}
