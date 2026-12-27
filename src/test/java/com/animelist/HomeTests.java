package com.animelist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.animelist.dto.request.AnimeForm;
import com.animelist.dto.request.CatalogueFilter;
import com.animelist.dto.request.NewsForm;
import com.animelist.dto.request.RandomFilter;
import com.animelist.model.Anime;
import com.animelist.model.Genre;
import com.animelist.repository.AnimeRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.CatalogueService;
import com.animelist.service.NewsService;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Set;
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
class HomeTests {
    private static final RequestPostProcessor ADMIN = user("boss").authorities(() -> "ADMIN");
    private static final RequestPostProcessor USER = user("fan").authorities(() -> "USER");
    /** No real title is that old. */
    private static final int YEAR = 1901;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private AnimeRepository animeRepository;
    @Autowired
    private AnimeService animeService;
    @Autowired
    private CatalogueService catalogueService;
    @Autowired
    private NewsService newsService;

    @Test
    void startingTitlesHaveGenres() {
        long without = animeRepository.count((anime, query, builder) ->
                builder.isEmpty(anime.<Set<Genre>>get("genres")));
        assertThat(without).isZero();
        assertThat(animeService.search("Атака титанов").getFirst().getGenres())
                .contains(Genre.ACTION, Genre.FANTASY).doesNotContain(Genre.COMEDY);
    }

    @Test
    void genresAreEditedAndFilterTheCatalogue() throws Exception {
        mvc.perform(post("/admin/anime/new").with(csrf()).with(ADMIN)
                        .param("title", "Музыкальные роботы").param("genres", "MUSIC", "MECHA"))
                .andExpect(status().is3xxRedirection());
        flushAndClear();
        Anime title = animeService.search("Музыкальные роботы").getFirst();
        assertThat(title.getSortedGenres()).containsExactly(Genre.MECHA, Genre.MUSIC);

        String search = "/catalogue?q=музыкальные роботы&genre=MUSIC";
        for (String url : List.of(search, search + "&genre=MECHA", search + "&genre=")) {
            mvc.perform(get(url).with(USER)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("/anime/" + title.getId())));
        }
        mvc.perform(get(search + "&genre=HORROR").with(USER))
                .andExpect(content().string(not(containsString("/anime/" + title.getId()))));
        mvc.perform(get("/anime/" + title.getId()).with(USER))
                .andExpect(content().string(containsString("/catalogue?genre=MUSIC")));
        CatalogueFilter filter = new CatalogueFilter();
        filter.setGenre(List.of(Genre.COMEDY, Genre.ROMANCE));
        assertThat(catalogueService.find(filter, 1).getTotalElements()).isGreaterThan(100);
        mvc.perform(get("/catalogue?genre=COMEDY&genre=ROMANCE").with(USER))
                .andExpect(content().string(containsString("genre=COMEDY&amp;genre=ROMANCE")));

        mvc.perform(post("/admin/anime/" + title.getId()).with(csrf()).with(ADMIN)
                .param("title", "Музыкальные роботы")).andExpect(status().is3xxRedirection());
        flushAndClear();
        assertThat(animeService.get(title.getId()).getGenres()).isEmpty();
    }

    @Test
    void homeShowsAiringTitlesAndNews() throws Exception {
        Long airing = anime("Выходящий тайтл", Anime.ReleaseStatus.AIRING, 2100, Genre.DRAMA);
        anime("Завершённый тайтл", Anime.ReleaseStatus.FINISHED, 2100, Genre.DRAMA);
        anime("Взрослый тайтл", Anime.ReleaseStatus.AIRING, 2100, Genre.HENTAI);
        NewsForm form = new NewsForm();
        form.setTitle("Самая свежая новость");
        form.setText("Текст");
        form.setPublished(true);
        newsService.save(null, form);
        flushAndClear();
        mvc.perform(get("/").with(USER)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Выходящий тайтл")))
                .andExpect(content().string(containsString("Самая свежая новость")))
                .andExpect(content().string(not(containsString("Завершённый тайтл"))))
                .andExpect(content().string(not(containsString("Взрослый тайтл"))));
        animeService.setHidden(airing, true);
        flushAndClear();
        mvc.perform(get("/").with(USER))
                .andExpect(content().string(not(containsString("Выходящий тайтл"))));
    }

    @Test
    void randomTitleFollowsTheChoice() throws Exception {
        Long drama = anime("Старая драма", Anime.ReleaseStatus.FINISHED, YEAR, Genre.DRAMA);
        Long sport = anime("Старый спорт", Anime.ReleaseStatus.FINISHED, YEAR, Genre.SPORTS);
        Long adult = anime("Старый взрослый", Anime.ReleaseStatus.FINISHED, YEAR, Genre.HENTAI);
        flushAndClear();
        mvc.perform(get("/random").with(USER)).andExpect(status().is3xxRedirection());
        String years = "/random?from=" + YEAR + "&to=" + YEAR;
        mvc.perform(get(years + "&genre=DRAMA").with(USER))
                .andExpect(redirectedUrl("/anime/" + drama));
        mvc.perform(get(years + "&genre=HENTAI").with(USER))
                .andExpect(redirectedUrl("/anime/" + adult));
        RandomFilter filter = new RandomFilter();
        filter.setTo(YEAR);
        for (int i = 0; i < 20; i++) {
            assertThat(catalogueService.findRandom(filter).orElseThrow().getId())
                    .isIn(drama, sport);
        }

        animeService.setHidden(drama, true);
        flushAndClear();
        mvc.perform(get(years + "&genre=DRAMA").with(USER))
                .andExpect(redirectedUrl("/#random"))
                .andExpect(flash().attributeExists("randomProblem"));
        filter.setGenre(List.of(Genre.DRAMA));
        mvc.perform(get("/").with(USER).flashAttr("random", filter)
                        .flashAttr("randomProblem", "Таких тайтлов нет"))
                .andExpect(content().string(containsString("Таких тайтлов нет")))
                .andExpect(content().string(containsString("value=\"" + YEAR + "\"")));
    }

    private Long anime(String title, Anime.ReleaseStatus status, int year, Genre genre) {
        AnimeForm form = new AnimeForm();
        form.setTitle(title);
        form.setStatus(status);
        form.setTotalEpisodes(12);
        form.setReleasedEpisodes(3);
        form.setReleaseYear(year);
        form.getGenres().add(genre);
        return catalogueService.save(null, form).getId();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
