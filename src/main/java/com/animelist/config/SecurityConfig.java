package com.animelist.config;

import static org.springframework.security.config.Customizer.withDefaults;

import com.animelist.model.Role;
import com.animelist.security.ViewMode;
import com.animelist.security.ViewModeFilter;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;

/**
 * The site is closed: everything except login and registration by invitation needs an account.
 */
@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR)
                        .permitAll()
                        .requestMatchers("/login", "/register", "/css/**", "/js/**").permitAll()
                        .requestMatchers("/admin/**", ViewMode.PATH).hasAuthority(Role.RoleName.ADMIN.name())
                        .anyRequest().authenticated())
                .addFilterAfter(new ViewModeFilter(), CsrfFilter.class)
                .formLogin(form -> form.loginPage("/login"))
                .logout(withDefaults())
                .headers(headers -> headers
                        // Registration links contain a secret code, so other sites must not see it.
                        .referrerPolicy(referrer -> referrer.policy(
                                ReferrerPolicyHeaderWriter.ReferrerPolicy.SAME_ORIGIN))
                        .addHeaderWriter(new StaticHeadersWriter(
                                "X-Robots-Tag", "noindex, nofollow")))
                .build();
    }
}
