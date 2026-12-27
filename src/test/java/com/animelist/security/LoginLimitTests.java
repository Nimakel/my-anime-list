package com.animelist.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

import com.animelist.dto.request.UserRequestDto;
import com.animelist.service.InvitationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LoginLimitTests {
    private static final String PASSWORD = "Password123!";
    private static final String STRANGER = "203.0.113.7";
    private static final String OWNER = "198.51.100.4";
    @Autowired
    private MockMvc mvc;
    @Autowired
    private InvitationService invitationService;

    @BeforeEach
    void registerOwner() {
        UserRequestDto form = new UserRequestDto();
        form.setLogin("limited");
        form.setPassword(PASSWORD);
        form.setRepeatPassword(PASSWORD);
        invitationService.register(invitationService.getForFirstAdmin().getCode(), form);
    }

    @Test
    void guessingStopsButTheOwnerStillGetsIn() throws Exception {
        for (int i = 0; i < LoginAttempts.LIMIT; i++) {
            login(STRANGER, i % 2 == 0 ? "limited" : " LIMITED ", "wrong", "/login?error");
        }
        // Even the right password is not checked any more.
        login(STRANGER, "limited", PASSWORD, "/login?wait");
        login(STRANGER, "somebody", "wrong", "/login?error");
        login(OWNER, "limited", PASSWORD, "/");
        mvc.perform(get("/login?wait"))
                .andExpect(content().string(containsString("Слишком много попыток входа")));
    }

    @Test
    void rightPasswordClearsMistakes() throws Exception {
        for (int round = 0; round < 2; round++) {
            for (int i = 1; i < LoginAttempts.LIMIT; i++) {
                login("192.0.2.9", "limited", "wrong", "/login?error");
            }
            login("192.0.2.9", "limited", PASSWORD, "/");
        }
    }

    @Test
    void pauseEndsAndMemoryIsLimited() {
        Instant[] now = {Instant.parse("2026-12-27T12:00:00Z")};
        LoginAttempts attempts = new LoginAttempts(new Clock() {
            @Override
            public ZoneOffset getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return now[0];
            }
        });
        for (int i = 0; i < LoginAttempts.LIMIT; i++) {
            assertThat(attempts.start("a", STRANGER)).isTrue();
        }
        assertThat(attempts.start("a", STRANGER)).isFalse();
        now[0] = now[0].plus(LoginAttempts.PAUSE);
        assertThat(attempts.start("a", STRANGER)).isTrue();

        for (int i = 0; i < LoginAttempts.MAX_KEYS + 5; i++) {
            attempts.start("login" + i, STRANGER);
        }
        assertThat(attempts).extracting("attempts")
                .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.MAP)
                .hasSizeLessThanOrEqualTo(LoginAttempts.MAX_KEYS);
    }

    @Test
    void addressesOfOneIpv6NetworkAreOneVisitor() {
        assertThat(address("2001:db8:1:2::1")).isEqualTo(address("2001:db8:1:2:ffff::9"))
                .isNotEqualTo(address("2001:db8:1:3::1"));
        assertThat(address(OWNER)).isEqualTo(OWNER);
        assertThat(address("not an address")).isEqualTo("not an address");
    }

    private String address(String value) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(LoginLimitFilter.VISITOR_ADDRESS, value);
        return LoginLimitFilter.address(request);
    }

    private void login(String address, String login, String password, String result)
            throws Exception {
        mvc.perform(post("/login").with(csrf()).header(LoginLimitFilter.VISITOR_ADDRESS, address)
                .param("username", login).param("password", password))
                .andExpect(redirectedUrl(result));
    }
}
