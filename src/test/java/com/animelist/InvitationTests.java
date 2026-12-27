package com.animelist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.animelist.model.Invitation;
import com.animelist.model.Role.RoleName;
import com.animelist.repository.InvitationRepository;
import com.animelist.service.InvitationService;
import com.animelist.service.UserService;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InvitationTests {
    private static final String PASSWORD = "long-password";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private InvitationService invitationService;
    @Autowired
    private InvitationRepository invitationRepository;
    @Autowired
    private UserService userService;

    @BeforeEach
    void createAdmin() throws Exception {
        register(invitationService.getForFirstAdmin().getCode(), "boss", PASSWORD, PASSWORD)
                .andExpect(redirectedUrl("/login?registered"));
    }

    @Test
    void strangersSeeOnlyTheLoginPage() throws Exception {
        mvc.perform(get("/")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/invitations")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(header().string("X-Robots-Tag", "noindex, nofollow"));
        mvc.perform(get("/register")).andExpect(view().name("invitation-invalid"));
    }

    @Test
    void invitedPersonRegistersOnceAndLogsIn() throws Exception {
        String code = invitationService.create("boss").getCode();
        mvc.perform(get("/register").param("code", code)).andExpect(view().name("register"));

        register(code, "friend", PASSWORD, PASSWORD)
                .andExpect(redirectedUrl("/login?registered"));
        register(code, "another", PASSWORD, PASSWORD)
                .andExpect(view().name("invitation-invalid"));

        assertThat(userService.findByLogin("another")).isEmpty();
        assertThat(userService.findByLogin("friend").orElseThrow().getRoles())
                .extracting("roleName").containsExactly(RoleName.USER);
        mvc.perform(formLogin().user("Friend").password(PASSWORD))
                .andExpect(authenticated().withUsername("friend"));
        mvc.perform(formLogin().user("friend").password("wrong"))
                .andExpect(unauthenticated());
    }

    @Test
    void onlyAdminManagesInvitations() throws Exception {
        mvc.perform(get("/admin/invitations").with(user("friend").authorities(() -> "USER")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/invitations").with(csrf())
                .with(user("friend").authorities(() -> "USER"))).andExpect(status().isForbidden());

        mvc.perform(post("/admin/invitations").with(csrf())
                        .with(user("boss").authorities(() -> "ADMIN")))
                .andExpect(redirectedUrl("/admin/invitations"));
        Invitation created = invitationRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(i -> i.getUsedBy() == null && i.getRole() == RoleName.USER)
                .findFirst().orElseThrow();
        mvc.perform(get("/admin/invitations").with(user("boss").authorities(() -> "ADMIN")))
                .andExpect(content().string(
                        containsString("http://localhost/register?code=" + created.getCode())));

        mvc.perform(post("/admin/invitations/" + created.getId() + "/revoke").with(csrf())
                .with(user("boss").authorities(() -> "ADMIN")));
        assertThat(invitationService.isUsable(created.getCode())).isFalse();
    }

    @Test
    void expiredInvitationIsRejected() throws Exception {
        Invitation invitation = invitationService.create("boss");
        invitation.setExpiresAt(Instant.now().minusSeconds(1));
        entityManager.flush();

        register(invitation.getCode(), "friend", PASSWORD, PASSWORD)
                .andExpect(view().name("invitation-invalid"));
        assertThat(userService.findByLogin("friend")).isEmpty();
    }

    @Test
    void wrongFormKeepsTheInvitationUsable() throws Exception {
        String code = invitationService.create("boss").getCode();

        register(code, "BOSS", PASSWORD, PASSWORD)
                .andExpect(content().string(containsString("Этот логин уже занят")));
        register(code, "друг", PASSWORD, PASSWORD)
                .andExpect(content().string(containsString("Логин: от 3 до 30")));
        register(code, "friend", "short", "short")
                .andExpect(content().string(containsString("Пароль: от 8 до 40")));
        register(code, "friend", PASSWORD, "different")
                .andExpect(content().string(containsString("Пароли не совпадают")))
                .andExpect(content().string(not(containsString(PASSWORD))));
        register(code, "friend", "ы".repeat(40), "ы".repeat(40))
                .andExpect(content().string(containsString("Пароль слишком длинный")));

        assertThat(invitationService.isUsable(code)).isTrue();
    }

    private ResultActions register(String code, String login, String password, String repeat)
            throws Exception {
        ResultActions result = mvc.perform(post("/register").with(csrf()).param("code", code)
                .param("login", login).param("password", password)
                .param("repeatPassword", repeat));
        entityManager.flush();
        return result;
    }
}
