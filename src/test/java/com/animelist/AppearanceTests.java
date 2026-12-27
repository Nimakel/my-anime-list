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
import com.animelist.model.Anime;
import com.animelist.model.Look;
import com.animelist.model.Order;
import com.animelist.model.User;
import com.animelist.service.AppearanceService;
import com.animelist.service.CatalogueService;
import com.animelist.service.PersonalListService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AppearanceTests {
    private static final RequestPostProcessor PAINTER = user("painter").authorities(() -> "USER");
    private static final RequestPostProcessor OTHER = user("other").authorities(() -> "USER");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private AppearanceService appearanceService;
    @Autowired
    private CatalogueService catalogueService;
    @Autowired
    private PersonalListService listService;

    @BeforeEach
    void createUsers() {
        for (String login : new String[] {"painter", "other"}) {
            User user = new User();
            user.setLogin(login);
            user.setPassword("hash");
            entityManager.persist(user);
        }
    }

    @Test
    void choiceIsPersonal() throws Exception {
        change("look", "SHELVES");
        change("palette", "12");
        change("dark", "false");
        mvc.perform(get("/top").with(PAINTER))
                .andExpect(content().string(containsString("/css/shelves.css")))
                .andExpect(content().string(containsString("/css/palette/12-light.css")));
        for (RequestPostProcessor user : new RequestPostProcessor[] {OTHER, PAINTER}) {
            mvc.perform(get("/login").with(user)).andExpect(status().isOk());
        }
        mvc.perform(get("/top").with(OTHER))
                .andExpect(content().string(containsString("/css/guide.css")))
                .andExpect(content().string(containsString("/css/palette/227-light.css")));
        mvc.perform(get("/login"))
                .andExpect(content().string(containsString("/css/guide.css")));

        change("reset", "true");
        assertThat(appearanceService.get("painter").look()).isEqualTo(Look.SHELVES);
        assertThat(appearanceService.get("painter").palette().number()).isEqualTo(289);
        assertThat(appearanceService.get("painter").dark()).isTrue();
        assertThat(appearanceService.get("painter").own()).isFalse();
    }

    @Test
    void ownPaletteStaysWithAnotherLook() throws Exception {
        change("palette", "300");
        change("look", "SHELVES");
        assertThat(appearanceService.get("painter").palette().number()).isEqualTo(300);
        assertThat(appearanceService.get("painter").dark()).isTrue();
    }

    @Test
    void wrongValuesAreRejected() throws Exception {
        for (String palette : new String[] {"0", "349"}) {
            mvc.perform(post("/appearance").with(csrf()).with(PAINTER).param("palette", palette))
                    .andExpect(status().isNotFound());
        }
        mvc.perform(post("/appearance").with(csrf()).with(PAINTER).param("look", "OTHER"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/css/palette/349-dark.css")).andExpect(status().isNotFound());
    }

    @Test
    void headerSwitchReturnsToTheSamePage() throws Exception {
        mvc.perform(post("/appearance").with(csrf()).with(PAINTER).param("dark", "true")
                        .param("back", "true").header("Referer", "http://localhost/top?x=1"))
                .andExpect(redirectedUrl("/top?x=1"));
        mvc.perform(get("/top").with(PAINTER))
                .andExpect(content().string(containsString("/css/palette/227-dark.css")))
                .andExpect(content().string(containsString("Включить светлую тему")));
        mvc.perform(post("/appearance").with(csrf()).with(PAINTER).param("dark", "false")
                        .param("back", "true").header("Referer", "https://evil.example//x.example"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void pageListsPalettesOfOneSize() throws Exception {
        mvc.perform(get("/appearance").with(PAINTER))
                .andExpect(content().string(containsString("value=\"227\"")))
                .andExpect(content().string(not(containsString("value=\"241\""))));
        mvc.perform(get("/appearance").param("size", "4").with(PAINTER))
                .andExpect(content().string(containsString("value=\"241\"")));
        mvc.perform(post("/appearance").with(csrf()).with(PAINTER)
                .param("palette", "5").param("size", "4"))
                .andExpect(redirectedUrl("/appearance?size=4"));
        mvc.perform(get("/css/palette/5-dark.css")).andExpect(status().isOk())
                .andExpect(content().contentType("text/css;charset=UTF-8"))
                .andExpect(content().string(containsString("color-scheme: dark")));
    }

    @Test
    void bothLooksShowTheCatalogueAndTheTitle() throws Exception {
        AnimeForm form = new AnimeForm();
        form.setTitle("Перекрашиваемый");
        form.setDescription("Описание для списка");
        form.setStatus(Anime.ReleaseStatus.FINISHED);
        form.setTotalEpisodes(12);
        Long id = catalogueService.save(null, form).getId();
        entityManager.flush();
        listService.setStatus("painter", id, Order.ListStatus.WATCHING);
        listService.setEpisodes("painter", id, 5);
        listService.rate("painter", id, 7);
        entityManager.flush();

        mvc.perform(get("/catalogue").param("q", "перекрашиваемый").with(PAINTER))
                .andExpect(content().string(containsString("Описание для списка")))
                .andExpect(content().string(containsString(">7,0</span>")))
                .andExpect(content().string(not(containsString("Смотрю сейчас"))));
        change("look", "SHELVES");
        mvc.perform(get("/").with(PAINTER))
                .andExpect(content().string(containsString("Смотрю сейчас")))
                .andExpect(content().string(containsString("Серии: 5 из 12")));
        mvc.perform(get("/catalogue").param("q", "перекрашиваемый").with(PAINTER))
                .andExpect(content().string(containsString("Перекрашиваемый")))
                .andExpect(content().string(not(containsString("Смотрю сейчас"))));
        for (String look : new String[] {"SHELVES", "GUIDE"}) {
            change("look", look);
            mvc.perform(get("/anime/" + id).with(PAINTER)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("Ваша оценка")))
                    .andExpect(content().string(containsString("Написать рецензию")))
                    .andExpect(content().string(containsString("Ваш комментарий")));
        }
    }

    private void change(String name, String value) throws Exception {
        mvc.perform(post("/appearance").with(csrf()).with(PAINTER).param(name, value))
                .andExpect(redirectedUrl("/appearance"));
        entityManager.flush();
    }
}
