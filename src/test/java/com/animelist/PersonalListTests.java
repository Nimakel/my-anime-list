package com.animelist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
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
import com.animelist.dto.request.ListFilter;
import com.animelist.dto.response.ListEntry;
import com.animelist.dto.response.Profile;
import com.animelist.exception.ListRuleException;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor.Job;
import com.animelist.model.Author;
import com.animelist.model.Order.ListStatus;
import com.animelist.model.User;
import com.animelist.service.AuthorService;
import com.animelist.service.CatalogueService;
import com.animelist.service.FavoriteService;
import com.animelist.service.PersonalListService;
import jakarta.persistence.EntityManager;
import java.util.List;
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
class PersonalListTests {
    private static final RequestPostProcessor OWNER = user("owner").authorities(() -> "USER");
    private static final RequestPostProcessor FRIEND = user("friend").authorities(() -> "USER");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PersonalListService listService;
    @Autowired
    private CatalogueService catalogueService;
    @Autowired
    private FavoriteService favoriteService;
    @Autowired
    private AuthorService authorService;

    @BeforeEach
    void createUsers() {
        for (String login : new String[] {"owner", "friend"}) {
            User account = new User();
            account.setLogin(login);
            account.setPassword("hash");
            entityManager.persist(account);
        }
    }

    @Test
    void episodesMoveTheStatus() {
        Long id = anime("Вышедший", Anime.ReleaseStatus.FINISHED, 12, 12);
        listService.setStatus("owner", id, ListStatus.PLANNED);

        listService.setEpisodes("owner", id, 1);
        assertThat(entry(id).status()).isEqualTo(ListStatus.WATCHING);
        listService.setEpisodes("owner", id, 12);
        assertThat(entry(id).status()).isEqualTo(ListStatus.COMPLETED);
        listService.setEpisodes("owner", id, 11);
        assertThat(entry(id).status()).isEqualTo(ListStatus.WATCHING);
        listService.setStatus("owner", id, ListStatus.ON_HOLD);
        listService.setEpisodes("owner", id, 10);
        assertThat(entry(id).status()).isEqualTo(ListStatus.ON_HOLD);
        listService.setStatus("owner", id, ListStatus.COMPLETED);
        assertThat(entry(id).episodesWatched()).isEqualTo(12);
    }

    @Test
    void airingTitleCannotBeCompletedAndUnreleasedCannotBeRated() {
        Long airing = anime("Выходящий", Anime.ReleaseStatus.AIRING, 12, 5);
        Long announced = anime("Анонс", Anime.ReleaseStatus.ANNOUNCED, null, 0);
        listService.setStatus("owner", airing, ListStatus.WATCHING);

        assertThatThrownBy(() -> listService.setStatus("owner", airing, ListStatus.COMPLETED))
                .isInstanceOf(ListRuleException.class);
        assertThatThrownBy(() -> listService.setEpisodes("owner", airing, 6))
                .isInstanceOf(ListRuleException.class);
        assertThatThrownBy(() -> listService.rate("owner", announced, 10))
                .isInstanceOf(ListRuleException.class);
        assertThatThrownBy(() -> listService.rate("owner", airing, 11))
                .isInstanceOf(ListRuleException.class);
        listService.setEpisodes("owner", airing, 5);
        assertThat(entry(airing).status()).isEqualTo(ListStatus.WATCHING);
    }

    @Test
    void ratingStaysOutsideTheListButShowsInProfileAndAverage() {
        Long id = anime("Оценённый", Anime.ReleaseStatus.FINISHED, 1, 1);
        listService.rate("owner", id, 6);
        listService.rate("owner", id, 9);
        listService.rate("friend", id, 8);
        flushAndClear();

        assertThat(listService.findEntry("owner", id)).isEmpty();
        assertThat(listService.getRatingSummary(id).average()).isEqualTo(8.5);
        assertThat(listService.getRatingSummary(id).votes()).isEqualTo(2);
        Profile profile = listService.getProfile("owner", new ListFilter(), false);
        assertThat(profile.otherRatings()).singleElement()
                .satisfies(rating -> assertThat(rating.getScore()).isEqualTo(9));

        listService.rate("owner", id, null);
        assertThat(listService.getRatingSummary(id).votes()).isEqualTo(1);
    }

    @Test
    void privateNoteNeverReachesGuests() throws Exception {
        Long id = anime("С заметкой", Anime.ReleaseStatus.FINISHED, 12, 12);
        listService.setStatus("owner", id, ListStatus.WATCHING);
        listService.setNote("owner", id, "Секретная мысль", false);
        flushAndClear();
        String url = "/users/owner";

        mvc.perform(get(url).with(OWNER))
                .andExpect(content().string(containsString("Секретная мысль")));
        mvc.perform(get(url + "?guest=true").with(OWNER))
                .andExpect(content().string(not(containsString("Секретная мысль"))));
        mvc.perform(get(url).with(FRIEND)).andExpect(status().isOk())
                .andExpect(content().string(containsString("С заметкой")))
                .andExpect(content().string(not(containsString("Секретная мысль"))))
                .andExpect(content().string(not(containsString("/list/"))));

        listService.setNote("owner", id, "Секретная мысль", true);
        flushAndClear();
        mvc.perform(get(url).with(FRIEND))
                .andExpect(content().string(containsString("Секретная мысль")));
        mvc.perform(get("/users/nobody").with(FRIEND)).andExpect(status().isNotFound());
    }

    @Test
    void listIsFilteredAndSorted() {
        Long first = anime("Ёлка", Anime.ReleaseStatus.FINISHED, 12, 12);
        Long second = anime("Арбуз", Anime.ReleaseStatus.FINISHED, 24, 24);
        listService.setStatus("owner", first, ListStatus.WATCHING);
        listService.setStatus("owner", second, ListStatus.PLANNED);
        listService.rate("owner", first, 10);
        flushAndClear();
        ListFilter filter = new ListFilter();

        filter.setSort(ListFilter.Sorting.SCORE);
        assertThat(listService.getProfile("owner", filter, true).entries())
                .extracting(e -> e.anime().getTitle()).containsExactly("Ёлка", "Арбуз");
        filter.setSort(ListFilter.Sorting.TITLE);
        assertThat(listService.getProfile("owner", filter, true).entries())
                .extracting(e -> e.anime().getTitle()).containsExactly("Арбуз", "Ёлка");
        filter.setQ("елк");
        assertThat(listService.getProfile("owner", filter, true).entries()).hasSize(1);
        filter.setQ(null);
        filter.setStatus(ListStatus.PLANNED);
        Profile planned = listService.getProfile("owner", filter, true);
        assertThat(planned.entries()).hasSize(1);
        assertThat(planned.total()).isEqualTo(2);
    }

    @Test
    void formsChangeOnlyTheOwnListAndReturnToTheSite() throws Exception {
        Long id = anime("Общий", Anime.ReleaseStatus.AIRING, 12, 5);
        String title = "/anime/" + id;
        mvc.perform(post(title + "/list/status").with(csrf()).with(OWNER)
                        .param("status", "WATCHING"))
                .andExpect(redirectedUrl(title + "#my"));
        mvc.perform(post(title + "/list/episodes").with(csrf()).with(OWNER)
                        .param("episodes", "3").param("back", "/users/owner?status=WATCHING"))
                .andExpect(redirectedUrl("/users/owner?status=WATCHING#anime-" + id));
        mvc.perform(post(title + "/rating").with(csrf()).with(OWNER)
                        .param("score", "7").param("back", "//evil.example/"))
                .andExpect(redirectedUrl(title + "#my"));
        mvc.perform(post(title + "/list/episodes").with(csrf()).with(OWNER)
                        .param("episodes", "6"))
                .andExpect(flash().attributeExists("problem"));
        flushAndClear();

        assertThat(entry(id)).satisfies(e -> {
            assertThat(e.episodesWatched()).isEqualTo(3);
            assertThat(e.score()).isEqualTo(7);
        });
        assertThat(listService.findEntry("friend", id)).isEmpty();
        mvc.perform(get(title).with(OWNER))
                .andExpect(content().string(containsString("Средняя оценка")))
                // Without this mark the changed status isn't saved.
                .andExpect(content().string(matchesPattern(
                        "(?s).*<form[^>]*/list/status[^>]*data-auto.*")));
        mvc.perform(get(title).with(FRIEND)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Добавить в список")));

        mvc.perform(post(title + "/list/remove").with(csrf()).with(OWNER));
        assertThat(listService.findEntry("owner", id)).isEmpty();
        assertThat(listService.findScore("owner", id)).contains(7);
    }

    @Test
    void favoritesAreShownInProfile() throws Exception {
        Author author = person("Автор Оригинала", Job.ORIGINAL_CREATOR);
        Author voice = person("Известный Сэйю", Job.VOICE_ACTOR);
        Long title = anime("Любимый тайтл", Anime.ReleaseStatus.FINISHED, 1, 1);
        for (String url : List.of("/people/" + author.getId(), "/people/" + voice.getId(),
                "/anime/" + title, "/anime/" + title)) {
            mvc.perform(post(url + "/favorite").with(csrf()).with(OWNER).param("favorite", "true"))
                    .andExpect(redirectedUrl(url));
        }
        flushAndClear();

        assertThat(favoriteService.getFavorites("owner")).satisfies(favorites -> {
            assertThat(favorites.titles()).extracting(Anime::getId).containsExactly(title);
            assertThat(favorites.people()).extracting(Author::getId)
                    .containsExactly(voice.getId(), author.getId());
        });
        assertThat(favoriteService.getFavorites("friend").isEmpty()).isTrue();
        mvc.perform(get("/users/owner").with(FRIEND))
                .andExpect(content().string(containsString("Любимый тайтл")))
                .andExpect(content().string(containsString("Автор Оригинала")));

        mvc.perform(post("/anime/" + title + "/favorite").with(csrf()).with(OWNER)
                .param("favorite", "false"));
        assertThat(favoriteService.isFavoriteTitle("owner", title)).isFalse();
    }

    private Author person(String name, Job mainJob) {
        Author person = new Author();
        person.setName(name);
        person.setMainJob(mainJob);
        return authorService.add(person);
    }

    private ListEntry entry(Long animeId) {
        return listService.findEntry("owner", animeId).orElseThrow();
    }

    private Long anime(String title, Anime.ReleaseStatus status, Integer total, int released) {
        AnimeForm form = new AnimeForm();
        form.setTitle(title);
        form.setStatus(status);
        form.setTotalEpisodes(total);
        form.setReleasedEpisodes(released);
        return catalogueService.save(null, form).getId();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
