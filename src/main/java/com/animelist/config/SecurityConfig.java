package com.animelist.config;

import static org.springframework.security.config.Customizer.withDefaults;

import com.animelist.model.Role;
import com.animelist.security.LoginAttempts;
import com.animelist.security.LoginLimitFilter;
import com.animelist.security.ViewMode;
import com.animelist.security.ViewModeFilter;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.security.web.session.HttpSessionEventPublisher;

/**
 * The site is closed: everything except login and registration by invitation needs an account.
 */
@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   SessionRegistry sessions,
                                                   LoginAttempts attempts) throws Exception {
        LoginLimitFilter loginLimit = new LoginLimitFilter(attempts);
        return http
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR)
                        .permitAll()
                        .requestMatchers("/login", "/register", "/css/**", "/js/**").permitAll()
                        .requestMatchers("/admin/users/*/admin")
                        .hasAuthority(Role.RoleName.OWNER.name())
                        .requestMatchers("/account/**", "/users").hasAnyAuthority(
                                Role.RoleName.USER.name(), Role.RoleName.ADMIN.name())
                        .requestMatchers("/admin/**", ViewMode.PATH).hasAuthority(Role.RoleName.ADMIN.name())
                        .anyRequest().authenticated())
                .addFilterAfter(new ViewModeFilter(), CsrfFilter.class)
                .addFilterBefore(loginLimit, UsernamePasswordAuthenticationFilter.class)
                .formLogin(form -> form.loginPage("/login")
                        .successHandler(loginLimit.successHandler()))
                .logout(withDefaults())
                // Lets the site end sessions after a change of password or rights.
                .sessionManagement(management -> management.sessionConcurrency(concurrency ->
                        concurrency.maximumSessions(-1).sessionRegistry(sessions)
                                .expiredUrl("/login?changed")))
                .headers(headers -> headers
                        // Registration links contain a secret code, so other sites must not see it.
                        .referrerPolicy(referrer -> referrer.policy(
                                ReferrerPolicyHeaderWriter.ReferrerPolicy.SAME_ORIGIN))
                        .addHeaderWriter(new StaticHeadersWriter(
                                "X-Robots-Tag", "noindex, nofollow")))
                .build();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Tells the registry when a session ends by itself. */
    @Bean
    public HttpSessionEventPublisher sessionEvents() {
        return new HttpSessionEventPublisher();
    }
}
