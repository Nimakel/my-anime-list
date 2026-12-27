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
import com.animelist.dto.request.CatalogueFilter;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor.Job;
import com.animelist.service.AnimeService;
import com.animelist.service.AuthorService;
import com.animelist.service.CatalogueService;
import com.animelist.service.StudioService;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CatalogueTests {
    private static final RequestPostProcessor USER = user("friend").authorities(() -> "USER");
    private static final RequestPostProcessor ADMIN = user("boss").authorities(() -> "ADMIN");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private CatalogueService catalogueService;
    @Autowired
    private AnimeService animeService;
    @Autowired
    private AuthorService authorService;
    @Autowired
    private StudioService studioService;

    @Test
    void startingCatalogueIsLoaded() {
        assertThat(catalogueService.find(new CatalogueFilter(), 1).getTotalElements())
                .isBetween(1000L, 1500L);
    }

    @Test
    void newTitlesJoinTheSeriesInOrder() {
        Anime film = animeService.search("Наруто: Последний фильм").getFirst();

        List<String> series = animeService.findAllBySeriesId(film.getSeries().getId()).stream()
                .map(Anime::getTitle).toList();
        assertThat(series).containsSubsequence("Наруто", "Наруто: Ураганные хроники",
                "Наруто: Последний фильм").doesNotHaveDuplicates();
        assertThat(film.getStudios()).isNotEmpty();
        assertThat(film.getAuthors()).isNotEmpty();
    }

    @Test
    void searchIgnoresCaseAndLetterYo() {
        save("Чёрный ящик 100%", null, null);

        assertThat(titles("черный ЯЩИК")).containsExactly("Чёрный ящик 100%");
        assertThat(titles("ящик 100%")).containsExactly("Чёрный ящик 100%");
        assertThat(titles("ящик_100")).isEmpty();
        assertThat(titles("shingeki no kyojin")).contains("Атака титанов");
    }

    @Test
    void titlePageShowsSeasonsInOrder() throws Exception {
        Anime second = save("Проверка. Сезон 2", "Проверочная серия", 2);
        Anime first = save("Проверка", "проверочная серия", 1);
        entityManager.flush();
        entityManager.clear();

        String page = mvc.perform(get("/anime/" + first.getId()).with(USER))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Хронология")))
                .andExpect(content().string(not(containsString("/admin/"))))
                .andReturn().getResponse().getContentAsString();

        assertThat(page.indexOf("/anime/" + first.getId() + "\""))
                .isBetween(0, page.indexOf("/anime/" + second.getId() + "\""));
        mvc.perform(get("/anime/999999").with(USER)).andExpect(status().isNotFound());
    }

    @Test
    void onlyAdminEditsTitles() throws Exception {
        Anime anime = save("Старое название", null, null);
        String url = "/admin/anime/" + anime.getId();
        mvc.perform(get(url).with(USER)).andExpect(status().isForbidden());
        mvc.perform(valid(post(url)).with(USER)).andExpect(status().isForbidden());

        mvc.perform(get(url).with(ADMIN)).andExpect(status().isOk());
        mvc.perform(valid(post(url)).with(ADMIN))
                .andExpect(redirectedUrl("/anime/" + anime.getId()));
        entityManager.flush();
        entityManager.clear();

        Anime saved = animeService.get(anime.getId());
        assertThat(saved.getTitle()).isEqualTo("Новое название");
        assertThat(saved.getReleasedEpisodes()).isEqualTo(12);
        assertThat(saved.getStudios()).extracting("name")
                .containsExactlyInAnyOrder("Bones", "MAPPA");
        assertThat(saved.getAuthors()).extracting("job")
                .containsExactlyInAnyOrder(Job.COMPOSER, Job.STORYBOARD_ARTIST);
    }

    @Test
    void impossibleValuesAreExplained() throws Exception {
        mvc.perform(post("/admin/anime/new").with(csrf()).with(ADMIN).param("title", " ")
                        .param("status", "AIRING").param("totalEpisodes", "5")
                        .param("releasedEpisodes", "6").param("episodeMinutes", "много")
                        .param("series", "Без номера"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Укажите название")))
                .andExpect(content().string(containsString("Введите целое число")))
                .andExpect(content().string(containsString("не может быть больше")))
                .andExpect(content().string(containsString("и серию, и номер")));
    }

    private MockHttpServletRequestBuilder valid(MockHttpServletRequestBuilder request) {
        String person = authorService.search("Naoko Yamada").getFirst().getId().toString();
        return request.with(csrf()).param("title", "Новое название").param("kind", "TV")
                .param("status", "FINISHED").param("totalEpisodes", "12")
                .param("releaseSeason", "").param("studios", ids("Bones"), ids("MAPPA"))
                .param("authors[COMPOSER]", person).param("authors[STORYBOARD_ARTIST]", person);
    }

    private String ids(String studio) {
        return studioService.search(studio).getFirst().getId().toString();
    }

    private List<String> titles(String query) {
        CatalogueFilter filter = new CatalogueFilter();
        filter.setQ(query);
        return catalogueService.find(filter, 1).map(Anime::getTitle).getContent();
    }

    private Anime save(String title, String series, Integer position) {
        AnimeForm form = form(title);
        form.setSeries(series);
        form.setSeriesPosition(position);
        return catalogueService.save(null, form);
    }

    private AnimeForm form(String title) {
        AnimeForm form = new AnimeForm();
        form.setTitle(title);
        return form;
    }
}
