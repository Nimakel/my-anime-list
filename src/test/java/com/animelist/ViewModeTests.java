package com.animelist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.animelist.dto.request.AnimeForm;
import com.animelist.model.User;
import com.animelist.security.ViewMode;
import com.animelist.service.CatalogueService;
import com.animelist.service.CommentService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ViewModeTests {
    private static final RequestPostProcessor ADMIN = user("boss").authorities(() -> "ADMIN");
    private static final RequestPostProcessor USER = user("fan").authorities(() -> "USER");
    private static final String FAVORITE = "В избранное";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private CatalogueService catalogueService;
    @Autowired
    private CommentService commentService;
    private final MockHttpSession session = new MockHttpSession();
    private String page;

    @BeforeEach
    void createTitleWithHiddenComment() {
        User boss = new User();
        boss.setLogin("boss");
        boss.setPassword("hash");
        entityManager.persist(boss);
        AnimeForm form = new AnimeForm();
        form.setTitle("Просматриваемый");
        form.setTotalEpisodes(12);
        Long id = catalogueService.save(null, form).getId();
        page = "/anime/" + id;
        commentService.setHidden(
                commentService.addToTitle(id, "boss", "Скрытая запись", false).getId(), true);
        entityManager.flush();
    }

    @Test
    void userViewHasNoAdminRights() throws Exception {
        look("USER", "http://localhost" + page + "?reviews=POSITIVE", page + "?reviews=POSITIVE");
        mvc.perform(get(page).session(session).with(ADMIN))
                .andExpect(content().string(containsString("как обычный пользователь")))
                .andExpect(content().string(containsString(FAVORITE)))
                .andExpect(content().string(not(containsString("Скрытая запись"))))
                .andExpect(content().string(not(containsString("/admin/"))));
        mvc.perform(get("/admin/moderation").session(session).with(ADMIN))
                .andExpect(status().isForbidden());

        mvc.perform(post("/view-as").session(session).with(csrf()).with(ADMIN))
                .andExpect(redirectedUrl("/"));
        mvc.perform(get("/admin/moderation").session(session).with(ADMIN))
                .andExpect(status().isOk());
        mvc.perform(get(page).session(session).with(ADMIN))
                .andExpect(content().string(containsString("Скрытая запись")));
    }

    @Test
    void guestOnlyReads() throws Exception {
        look("GUEST", "https://evil.example//other.example/", "/");
        for (String url : new String[] {page, "/", "/people", "/heroes", "/users/boss"}) {
            mvc.perform(get(url).session(session).with(ADMIN))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("как гость без аккаунта")))
                    .andExpect(content().string(containsString("Войти")))
                    .andExpect(content().string(not(containsString("Выйти"))));
        }
        mvc.perform(get(page).session(session).with(ADMIN))
                .andExpect(content().string(not(containsString(FAVORITE))))
                .andExpect(content().string(not(containsString("<textarea"))))
                .andExpect(content().string(not(containsString("name=\"score\""))))
                .andExpect(content().string(not(containsString("Добавить в список"))));
        mvc.perform(post(page + "/comments").session(session).with(csrf()).with(ADMIN)
                        .param("text", "От гостя"))
                .andExpect(status().isForbidden());
    }

    @Test
    void modeGivesNothingToOthers() throws Exception {
        mvc.perform(post("/view-as").session(session).with(csrf()).with(USER)
                .param("mode", "GUEST")).andExpect(status().isForbidden());
        session.setAttribute(ViewMode.ATTRIBUTE, ViewMode.USER);
        mvc.perform(get("/admin/moderation").session(session).with(USER))
                .andExpect(status().isForbidden());
        MockHttpSession anonymous = new MockHttpSession();
        anonymous.setAttribute(ViewMode.ATTRIBUTE, ViewMode.GUEST);
        mvc.perform(get(page).session(anonymous)).andExpect(status().is3xxRedirection());
        mvc.perform(get(page).with(USER))
                .andExpect(content().string(not(containsString("Посмотреть как"))));
        assertThat(session.getAttribute(ViewMode.ATTRIBUTE)).isEqualTo(ViewMode.USER);
    }

    private void look(String mode, String from, String expected) throws Exception {
        mvc.perform(post("/view-as").session(session).with(csrf()).with(ADMIN)
                        .header("Referer", from).param("mode", mode))
                .andExpect(redirectedUrl(expected));
    }
}
