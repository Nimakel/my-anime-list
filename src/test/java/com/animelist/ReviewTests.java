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
import com.animelist.dto.response.ReviewView;
import com.animelist.model.Anime;
import com.animelist.model.Review.ReviewType;
import com.animelist.model.User;
import com.animelist.service.CatalogueService;
import com.animelist.service.CommentService;
import com.animelist.service.PersonalListService;
import com.animelist.service.ReviewService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReviewTests {
    private static final RequestPostProcessor AUTHOR = user("author").authorities(() -> "USER");
    private static final RequestPostProcessor READER = user("reader").authorities(() -> "USER");
    private static final RequestPostProcessor ADMIN = user("boss").authorities(() -> "ADMIN");
    private static final String TEXT = "Достаточно длинный текст рецензии, чтобы её приняли. ";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private CatalogueService catalogueService;
    @Autowired
    private PersonalListService listService;
    @Autowired
    private ReviewService reviewService;
    @Autowired
    private CommentService commentService;

    @BeforeEach
    void createUsers() {
        for (String login : new String[] {"author", "reader"}) {
            User account = new User();
            account.setLogin(login);
            account.setPassword("hash");
            entityManager.persist(account);
        }
    }

    @Test
    void secondReviewReplacesTheFirstAndShowsTheScore() throws Exception {
        Long id = anime(Anime.ReleaseStatus.FINISHED);
        listService.rate("author", id, 9);
        send(id, "POSITIVE", "Первый заголовок", TEXT).andExpect(redirectedUrl("/anime/" + id + "#reviews"));
        send(id, "NEGATIVE", "<b>Второй</b>", TEXT);
        flushAndClear();

        assertThat(reviewService.findAllByAnimeId(id, false)).singleElement().satisfies(view -> {
            assertThat(view.review().getType()).isEqualTo(ReviewType.NEGATIVE);
            assertThat(view.score()).isEqualTo(9);
        });
        for (String url : new String[] {"/anime/" + id, "/users/author"}) {
            mvc.perform(get(url).with(READER))
                    .andExpect(content().string(containsString("&lt;b&gt;Второй&lt;/b&gt;")))
                    .andExpect(content().string(containsString("Негативная")));
        }
        mvc.perform(get("/anime/" + id + "?reviews=POSITIVE").with(READER))
                .andExpect(content().string(containsString("Таких рецензий пока нет")))
                .andExpect(content().string(not(containsString("Второй"))));
    }

    @Test
    void mistakesKeepTheText() throws Exception {
        Long id = anime(Anime.ReleaseStatus.FINISHED);
        send(id, "POSITIVE", "Заголовок", "Коротко")
                .andExpect(flash().attributeExists("reviewError", "reviewDraft"));
        send(id, "POSITIVE", " ", TEXT).andExpect(flash().attributeExists("reviewError"));
        mvc.perform(post("/anime/" + id + "/review").with(csrf()).with(AUTHOR)
                        .param("title", "Без типа").param("text", TEXT))
                .andExpect(flash().attributeExists("reviewError"));
        send(anime(Anime.ReleaseStatus.ANNOUNCED), "POSITIVE", "Заголовок", TEXT)
                .andExpect(flash().attributeExists("reviewError"));
        assertThat(reviewService.findAllByLogin("author", true)).isEmpty();
    }

    @Test
    void hiddenReviewIsSeenOnlyByItsAuthorAndAdmin() throws Exception {
        Long id = anime(Anime.ReleaseStatus.FINISHED);
        send(id, "NEUTRAL", "Спорный заголовок", TEXT);
        ReviewView view = reviewService.findAllByAnimeId(id, true).getFirst();
        String hide = "/admin/reviews/" + view.review().getId() + "/hidden";

        mvc.perform(post(hide).with(csrf()).with(AUTHOR).param("hidden", "true"))
                .andExpect(status().isForbidden());
        mvc.perform(post(hide).with(csrf()).with(ADMIN).param("hidden", "true"))
                .andExpect(redirectedUrl("/anime/" + id + "#reviews"));
        send(id, "NEUTRAL", "Спорный заголовок", TEXT + "Правка не возвращает её.");
        flushAndClear();

        mvc.perform(get("/anime/" + id).with(READER))
                .andExpect(content().string(not(containsString("Спорный заголовок"))));
        mvc.perform(get("/users/author").with(READER))
                .andExpect(content().string(not(containsString("Спорный заголовок"))));
        mvc.perform(get("/users/author?guest=true").with(AUTHOR))
                .andExpect(content().string(not(containsString("Спорный заголовок"))));
        mvc.perform(get("/anime/" + id).with(AUTHOR))
                .andExpect(content().string(containsString("Вашу рецензию скрыл администратор")));
        mvc.perform(get("/anime/" + id).with(ADMIN))
                .andExpect(content().string(containsString("Спорный заголовок")));

        mvc.perform(post("/anime/" + id + "/review/delete").with(csrf()).with(READER));
        assertThat(reviewService.findOwn("author", id)).isPresent();
        mvc.perform(post("/anime/" + id + "/review/delete").with(csrf()).with(AUTHOR));
        assertThat(reviewService.findOwn("author", id)).isEmpty();
    }

    @Test
    void titleHasCommentsWithSpoilers() throws Exception {
        Long id = anime(Anime.ReleaseStatus.ANNOUNCED);
        String page = "/anime/" + id;
        mvc.perform(post(page + "/comments").with(csrf()).with(AUTHOR).param("text", " "))
                .andExpect(flash().attributeExists("commentError"));
        mvc.perform(post(page + "/comments").with(csrf()).with(AUTHOR)
                        .param("text", "Тайна финала").param("spoiler", "true"))
                .andExpect(redirectedUrl(page + "#comments"));
        Long comment = commentService.findAllByAnimeId(id, false).getFirst().getId();
        mvc.perform(get(page).with(READER))
                .andExpect(content().string(containsString("Тайна финала")))
                .andExpect(content().string(containsString("<summary>Спойлер</summary>")));

        mvc.perform(post("/admin/comments/" + comment + "/hidden").with(csrf()).with(ADMIN)
                        .param("hidden", "true"))
                .andExpect(redirectedUrl(page + "#comments"));
        mvc.perform(get(page).with(READER))
                .andExpect(content().string(not(containsString("Тайна финала"))));
        mvc.perform(post("/comments/" + comment + "/delete").with(csrf()).with(AUTHOR))
                .andExpect(redirectedUrl(page + "#comments"));
        assertThat(commentService.findAllByAnimeId(id, true)).isEmpty();
    }

    private ResultActions send(Long id, String type, String title, String text) throws Exception {
        return mvc.perform(post("/anime/" + id + "/review").with(csrf()).with(AUTHOR)
                .param("type", type).param("title", title).param("text", text));
    }

    private Long anime(Anime.ReleaseStatus status) {
        AnimeForm form = new AnimeForm();
        form.setTitle("Тайтл " + status);
        form.setStatus(status);
        form.setTotalEpisodes(12);
        form.setReleasedEpisodes(status == Anime.ReleaseStatus.FINISHED ? 12 : 0);
        return catalogueService.save(null, form).getId();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
