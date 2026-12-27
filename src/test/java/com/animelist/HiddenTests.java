package com.animelist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import com.animelist.dto.request.ListFilter;
import com.animelist.dto.request.NewsForm;
import com.animelist.dto.request.ReviewForm;
import com.animelist.dto.response.ImportReport;
import com.animelist.dto.response.Profile;
import com.animelist.exception.NotFoundException;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.AnimeHero;
import com.animelist.model.Author;
import com.animelist.model.Hero;
import com.animelist.model.NamedEntity;
import com.animelist.model.Order;
import com.animelist.model.Review;
import com.animelist.model.Studio;
import com.animelist.model.User;
import com.animelist.security.ViewMode;
import com.animelist.service.AnimeService;
import com.animelist.service.AuthorService;
import com.animelist.service.CatalogueService;
import com.animelist.service.CommentService;
import com.animelist.service.FavoriteService;
import com.animelist.service.HeroService;
import com.animelist.service.ImageService;
import com.animelist.service.ImageService.Subject;
import com.animelist.service.ListImportService;
import com.animelist.service.NewsService;
import com.animelist.service.PersonalListService;
import com.animelist.service.ReviewService;
import com.animelist.service.StudioService;
import jakarta.persistence.EntityManager;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.imageio.ImageIO;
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
class HiddenTests {
    private static final RequestPostProcessor ADMIN = user("boss").authorities(() -> "ADMIN");
    private static final RequestPostProcessor USER = user("fan").authorities(() -> "USER");
    private static final String TITLE = "Прячущийся тайтл";
    private static final String SEASON = "Второй сезон прятки";
    private static final String PERSON = "Прячущийся Режиссёр";
    private static final String HERO = "Прячущийся Герой";
    private static final String STUDIO = "Прячущаяся Студия";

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
    private HeroService heroService;
    @Autowired
    private StudioService studioService;
    @Autowired
    private PersonalListService listService;
    @Autowired
    private FavoriteService favoriteService;
    @Autowired
    private ReviewService reviewService;
    @Autowired
    private CommentService commentService;
    @Autowired
    private NewsService newsService;
    @Autowired
    private ImageService imageService;
    @Autowired
    private ListImportService importService;

    private Long title;
    private Long season;
    private Long person;
    private Long hero;
    private Long studio;

    @BeforeEach
    void setUp() {
        User account = new User();
        account.setLogin("fan");
        account.setPassword("x");
        entityManager.persist(account);
        person = persist(new Author(), PERSON);
        hero = persist(new Hero(), HERO);
        studio = persist(new Studio(), STUDIO);
        title = anime(TITLE);
        season = anime(SEASON);
        favoriteService.setFavoriteTitle("fan", title, true);
        favoriteService.setFavoritePerson("fan", person, true);
        favoriteService.setFavoriteHero("fan", hero, true);
        listService.setStatus("fan", title, Order.ListStatus.WATCHING);
        listService.rate("fan", title, 10);
        listService.rate("fan", season, 6);
        ReviewForm review = new ReviewForm();
        review.setType(Review.ReviewType.NEUTRAL);
        review.setTitle("Рецензия");
        review.setText("Текст рецензии подходящей длины. ".repeat(3));
        reviewService.save("fan", title, review);
        commentService.addToTitle(title, "fan", "Комментарий", false);
        flushAndClear();
    }

    @Test
    void hiddenTitleDisappearsEverywhereAndComesBackWithItsData() throws Exception {
        String[] pages = {"/catalogue?q=Прячущийся", "/top", "/anime/" + season, "/people/" + person,
                "/heroes/" + hero, "/heroes", "/users/fan", "/catalogue?studio=" + studio};
        for (String page : pages) {
            see(page, USER, TITLE);
        }

        hide("/admin/anime/" + title, true, "/anime/" + title);
        for (String page : pages) {
            miss(page, USER, TITLE);
            miss(page, ADMIN, TITLE);
        }
        Profile profile = profile();
        assertThat(profile.total()).isZero();
        assertThat(profile.averageScore()).isEqualTo(6);
        assertThat(listService.getWatching("fan", 5)).isEmpty();
        assertThat(listService.findTopPlace(title)).isEmpty();
        assertThat(favoriteService.getFavorites("fan").titles()).isEmpty();
        assertThat(reviewService.findAllByLogin("fan", true)).isEmpty();
        assertThat(authorService.countTitles().get(person)).isEqualTo(1);
        assertThat(studioService.countTitles().get(studio)).isEqualTo(1);
        flushAndClear();

        hide("/admin/anime/" + title, false, "/anime/" + title);
        for (String page : pages) {
            see(page, USER, TITLE);
        }
        assertThat(profile().total()).isEqualTo(1);
        assertThat(listService.findScore("fan", title)).contains(10);
        assertThat(animeService.countUserContent(title))
                .isEqualTo(new AnimeService.UserContent(1, 1, 1, 1));
    }

    @Test
    void hiddenPersonHeroAndStudioDisappearEverywhere() throws Exception {
        NewsForm form = new NewsForm();
        form.setTitle("Новость");
        form.setText("Текст");
        form.setPublished(true);
        form.setPeople(List.of(person));
        form.setStudios(List.of(studio));
        String news = "/news/" + newsService.save(null, form).getId();
        flushAndClear();
        String[] people = {"/people?q=Прячущийся", "/anime/" + title, "/users/fan", news};
        String[] heroes = {"/heroes?q=Прячущийся", "/anime/" + title, "/users/fan",
                "/heroes?anime=" + title};
        String[] studios = {"/catalogue", "/catalogue?q=Прячущийся", "/anime/" + title, news};

        hide("/admin/people/" + person, true, "/people/" + person);
        hide("/admin/heroes/" + hero, true, "/heroes/" + hero);
        hide("/admin/studios/" + studio, true, "/catalogue?studio=" + studio);
        assertGone(people, PERSON);
        assertGone(heroes, HERO);
        assertGone(studios, STUDIO);
        miss("/admin/studios?q=Прячущаяся", ADMIN, "/admin/studios/" + studio);
        mvc.perform(get("/catalogue?studio=" + studio).with(USER)).andExpect(status().isNotFound());
        mvc.perform(get("/news?person=" + person).with(USER)).andExpect(status().isNotFound());
        mvc.perform(get("/news?studio=" + studio).with(USER)).andExpect(status().isNotFound());
        see("/catalogue?studio=" + studio, ADMIN, "Скрыто.");

        // Saving a title or an article must not lose the hidden links.
        catalogueService.save(title, catalogueService.getForm(title));
        flushAndClear();
        hide("/admin/people/" + person, false, "/people/" + person);
        hide("/admin/heroes/" + hero, false, "/heroes/" + hero);
        hide("/admin/studios/" + studio, false, "/catalogue?studio=" + studio);
        for (String page : people) {
            see(page, USER, PERSON);
        }
        for (String page : heroes) {
            see(page, USER, HERO);
        }
        for (String page : studios) {
            see(page, USER, STUDIO);
        }
    }

    @Test
    void onlyAdminsOpenAndChangeHiddenRecords() throws Exception {
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(9, 9, BufferedImage.TYPE_INT_RGB), "png", file);
        imageService.save(Subject.ANIME, title, file.toByteArray(), null);
        String image = "/images/" + animeService.get(title).getImageId();
        animeService.setHidden(title, true);
        authorService.setHidden(person, true);
        heroService.setHidden(hero, true);
        flushAndClear();

        String hex = "/anime/0x" + Long.toHexString(title);
        for (String page : List.of("/anime/" + title, "/people/" + person, "/heroes/" + hero,
                image, hex)) {
            mvc.perform(get(page).with(USER)).andExpect(status().isNotFound());
            mvc.perform(get(page).with(ADMIN)).andExpect(status().isOk());
            mvc.perform(get(page).with(ADMIN)
                            .sessionAttr(ViewMode.ATTRIBUTE, ViewMode.USER))
                    .andExpect(status().isNotFound());
        }
        see("/anime/" + title, ADMIN, "Вернуть на сайт");
        mvc.perform(post("/anime/" + title + "/rating").param("score", "1")
                .with(csrf()).with(USER)).andExpect(status().isNotFound());
        mvc.perform(post("/people/" + person + "/comments").param("text", "Привет")
                .with(csrf()).with(USER)).andExpect(status().isNotFound());
        mvc.perform(post("/admin/anime/" + title + "/hidden").param("hidden", "false")
                .with(csrf()).with(USER)).andExpect(status().isForbidden());
        assertThat(listService.findScore("fan", title)).contains(10);
        assertThat(commentService.findAllByPersonId(person, true)).isEmpty();
    }

    @Test
    void hiddenElementsAreListedByKind() throws Exception {
        String page = "/admin/hidden";
        mvc.perform(get(page).with(USER)).andExpect(status().isForbidden());
        miss(page, ADMIN, TITLE);
        animeService.setHidden(title, true);
        authorService.setHidden(person, true);
        heroService.setHidden(hero, true);
        studioService.setHidden(studio, true);
        flushAndClear();

        for (String name : List.of(TITLE, PERSON, HERO, STUDIO)) {
            see(page, ADMIN, name);
        }
        see(page + "?kind=ANIME", ADMIN, TITLE);
        miss(page + "?kind=ANIME", ADMIN, PERSON);
        see(page + "?kind=PEOPLE", ADMIN, PERSON);
        miss(page + "?kind=PEOPLE", ADMIN, HERO);
        see(page + "?kind=HEROES", ADMIN, HERO);
        see(page + "?kind=STUDIOS", ADMIN, STUDIO);
        mvc.perform(post("/admin/heroes/" + hero + "/hidden").param("hidden", "false")
                        .param("list", "true").with(csrf()).with(ADMIN))
                .andExpect(redirectedUrl(page));
        flushAndClear();
        miss(page, ADMIN, HERO);
    }

    @Test
    void onlyHiddenRecordsAreDeletedForGood() throws Exception {
        see("/admin/heroes/" + hero, ADMIN, "Удалить навсегда можно только скрытый элемент");
        miss("/admin/heroes/" + hero, ADMIN, "Да, удалить навсегда");
        assertThatThrownBy(() -> heroService.delete(hero)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> studioService.delete(studio))
                .isInstanceOf(NotFoundException.class);

        heroService.setHidden(hero, true);
        flushAndClear();
        see("/admin/heroes/" + hero, ADMIN, "Да, удалить навсегда");
        mvc.perform(post("/admin/heroes/" + hero + "/delete").with(csrf()).with(ADMIN))
                .andExpect(redirectedUrl("/admin/hidden"));
        flushAndClear();
        assertThat(heroService.find(hero)).isEmpty();
        assertThat(animeService.get(title).getHeroes()).isEmpty();
        assertThat(favoriteService.getFavorites("fan").heroes()).isEmpty();
    }

    @Test
    void importAndDuplicateChecksKnowAboutHiddenRecords() throws Exception {
        authorService.setHidden(person, true);
        animeService.setHidden(season, true);
        flushAndClear();
        assertThat(authorService.isNameTaken(null, PERSON)).isTrue();
        see("/admin/people/search?q=Прячущийся", ADMIN, "скрыто");
        see("/admin/anime/search?q=прятки", ADMIN, "скрыто");

        ImportReport report = importService.importList("fan", """
                [{"target_title": "%s", "target_id": 987654321, "target_type": "Anime",
                  "status": "planned", "episodes": 0, "score": 0}]"""
                .formatted(SEASON).getBytes(StandardCharsets.UTF_8), false);
        assertThat(report.added()).isZero();
        assertThat(report.missing()).hasSize(1);
    }

    private void assertGone(String[] pages, String name) throws Exception {
        for (String page : pages) {
            miss(page, USER, name);
            miss(page, ADMIN, name);
        }
    }

    private void hide(String url, boolean hidden, String target) throws Exception {
        mvc.perform(post(url + "/hidden").param("hidden", String.valueOf(hidden))
                .with(csrf()).with(ADMIN)).andExpect(redirectedUrl(target));
        flushAndClear();
    }

    private void see(String url, RequestPostProcessor who, String text) throws Exception {
        mvc.perform(get(url).with(who)).andExpect(status().isOk())
                .andExpect(content().string(containsString(text)));
        flushAndClear();
    }

    private void miss(String url, RequestPostProcessor who, String text) throws Exception {
        mvc.perform(get(url).with(who)).andExpect(status().isOk())
                .andExpect(content().string(not(containsString(text))));
        flushAndClear();
    }

    private Profile profile() {
        return listService.getProfile("fan", new ListFilter(), true);
    }

    private Long persist(NamedEntity entity, String name) {
        entity.setName(name);
        entityManager.persist(entity);
        return entity.getId();
    }

    private Long anime(String name) {
        AnimeForm form = new AnimeForm();
        form.setTitle(name);
        form.setSeries("Серия пряток");
        form.setStatus(Anime.ReleaseStatus.FINISHED);
        form.setTotalEpisodes(12);
        form.setStudios(List.of(studio));
        form.getAuthors().put(AnimeAuthor.Job.DIRECTOR, List.of(person));
        form.getHeroes().put(AnimeHero.HeroRole.MAIN, List.of(hero));
        return catalogueService.save(null, form).getId();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
