package com.animelist.config;

import com.animelist.model.Role;
import com.animelist.service.InvitationService;
import com.animelist.service.RoleService;
import com.animelist.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * While the site has no administrator, prints a registration link for one at startup.
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class FirstAdminInvitation implements ApplicationRunner {
    private final UserService userService;
    private final RoleService roleService;
    private final InvitationService invitationService;
    @Value("${app.local-url}")
    private String localUrl;

    @Override
    public void run(ApplicationArguments args) {
        if (userService.findByRole(roleService.getByName(Role.RoleName.ADMIN)).isEmpty()) {
            log.info("""

                    ============================================================
                    Создайте аккаунт администратора по ссылке:
                    {}/register?code={}
                    ============================================================""",
                    localUrl, invitationService.getForFirstAdmin().getCode());
        }
    }
}
