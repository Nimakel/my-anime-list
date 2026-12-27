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
import com.animelist.model.AnimeHero;
import com.animelist.model.AnimeHero.HeroRole;
import com.animelist.model.Hero;
import com.animelist.model.User;
import com.animelist.service.AnimeService;
import com.animelist.service.CatalogueService;
import com.animelist.service.CommentService;
import com.animelist.service.FavoriteService;
import com.animelist.service.HeroService;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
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
class HeroTests {
    private static final RequestPostProcessor ADMIN = user("boss").authorities(() -> "ADMIN");
    private static final RequestPostProcessor USER = user("fan").authorities(() -> "USER");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private HeroService heroService;
    @Autowired
    private CatalogueService catalogueService;
    @Autowired
    private AnimeService animeService;
    @Autowired
    private CommentService commentService;
    @Autowired
    private FavoriteService favoriteService;

    @BeforeEach
    void createUser() {
        User account = new User();
        account.setLogin("fan");
        account.setPassword("hash");
        entityManager.persist(account);
    }

    @Test
    void heroIsCreatedAndStatusIsUnderSpoiler() throws Exception {
        mvc.perform(post("/admin/heroes/new").with(csrf()).with(USER).param("name", "Герой"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/heroes/new").with(csrf()).with(ADMIN)
                        .param("name", "Проверочный Герой").param("aliases", "Test Hero")
                        .param("description", "О герое").param("lifeStatus", "DEAD"))
                .andExpect(status().is3xxRedirection());
        Hero hero = heroService.search("test hero").getFirst();
        assertThat(hero.getLifeStatus()).isEqualTo(Hero.LifeStatus.DEAD);

        mvc.perform(get("/heroes/" + hero.getId()).with(USER))
                .andExpect(content().string(containsString("О герое")))
                .andExpect(content().string(containsString("Спойлер</summary><p><b>Мёртв</b>")));
        mvc.perform(get("/heroes?q=Проверочный").with(USER))
                .andExpect(content().string(containsString("Проверочный Герой")))
                .andExpect(content().string(not(containsString("Мёртв"))));
    }

    @Test
    void roleBelongsToTheTitle() throws Exception {
        Long hero = hero("Меняющий Роль").getId();
        Long first = title("Первый сезон", HeroRole.MAIN, hero);
        Long second = title("Второй сезон", HeroRole.EPISODIC, hero);
        flushAndClear();
        mvc.perform(get("/heroes/" + hero).with(USER))
                .andExpect(content().string(containsString("Главный герой")))
                .andExpect(content().string(containsString("Эпизодический персонаж")));
        Hero other = hero("Чужой Персонаж");
        title("Третий тайтл", HeroRole.MAIN, other.getId());
        entityManager.flush();
        mvc.perform(get("/heroes?anime=" + second).with(USER))
                .andExpect(content().string(containsString("Меняющий Роль")))
                .andExpect(content().string(containsString("Эпизодический персонаж")))
                .andExpect(content().string(containsString("Найдено: 1")))
                .andExpect(content().string(not(containsString("Чужой Персонаж"))));
        mvc.perform(get("/heroes?q=чужой&anime=" + second).with(USER))
                .andExpect(content().string(containsString("Никого не нашлось")));
        mvc.perform(get("/anime/" + second).with(USER))
                .andExpect(content().string(containsString("Меняющий Роль")));

        // The same hero in two lists by mistake.
        mvc.perform(post("/admin/anime/" + first).with(csrf()).with(ADMIN)
                        .param("title", "Первый сезон").param("kind", "TV")
                        .param("status", "FINISHED")
                        .param("heroes[BACKGROUND]", hero.toString())
                        .param("heroes[SECONDARY]", hero.toString()))
                .andExpect(redirectedUrl("/anime/" + first));
        flushAndClear();
        assertThat(animeService.get(first).getHeroes()).singleElement()
                .extracting(AnimeHero::getRole).isEqualTo(HeroRole.SECONDARY);
        mvc.perform(get("/admin/anime/" + first).with(ADMIN))
                .andExpect(content().string(containsString("Меняющий Роль")));
    }

    @Test
    void heroIsLinkedToTitlesFromTheHeroForm() throws Exception {
        Hero other = hero("Сосед По Тайтлу");
        Long hero = hero("Кочующий Герой").getId();
        Long first = title("Прикреплённый первый", HeroRole.MAIN, other.getId());
        Long second = title("Прикреплённый второй", HeroRole.MAIN, hero);
        Long third = title("Прикреплённый третий", HeroRole.EPISODIC, hero);
        flushAndClear();

        mvc.perform(get("/admin/heroes/" + hero).with(ADMIN))
                .andExpect(content().string(containsString("Прикреплённый второй")))
                .andExpect(content().string(not(containsString("Прикреплённый первый"))));
        // The first title is new, the second changes the role, the third is removed.
        mvc.perform(post("/admin/heroes/" + hero).with(csrf()).with(ADMIN)
                        .param("name", "Кочующий Герой").param("withWorks", "true")
                        .param("works[MAIN]", first.toString())
                        .param("works[SECONDARY]", second.toString(), first.toString()))
                .andExpect(redirectedUrl("/heroes/" + hero));
        flushAndClear();
        assertThat(heroService.getRoles(first)).containsOnly(
                Map.entry(other.getId(), HeroRole.MAIN), Map.entry(hero, HeroRole.MAIN));
        assertThat(heroService.getRoles(second)).containsOnly(
                Map.entry(hero, HeroRole.SECONDARY));
        assertThat(heroService.getRoles(third)).isEmpty();
        mvc.perform(get("/anime/" + first).with(USER))
                .andExpect(content().string(containsString("Кочующий Герой")));

        // Without the lists in the form the links stay.
        mvc.perform(post("/admin/heroes/" + hero).with(csrf()).with(ADMIN)
                .param("name", "Кочующий Герой"));
        flushAndClear();
        assertThat(heroService.getRoles(first)).containsKey(hero);
    }

    @Test
    void mergeMovesTitlesCommentsAndFavorites() {
        Hero main = hero("Основной Герой");
        Hero duplicate = hero("Повтор Записи");
        duplicate.setLifeStatus(Hero.LifeStatus.ALIVE);
        Long both = title("Общий", HeroRole.MAIN, main.getId());
        Long other = title("Другой", HeroRole.BACKGROUND, duplicate.getId());
        commentService.addToHero(duplicate.getId(), "fan", "Комментарий", false);
        favoriteService.setFavoriteHero("fan", duplicate.getId(), true);
        flushAndClear();

        heroService.merge(duplicate.getId(), main.getId());
        flushAndClear();
        assertThat(animeService.findAllByHeroId(main.getId())).extracting(Anime::getId)
                .containsExactlyInAnyOrder(both, other);
        assertThat(commentService.findAllByHeroId(main.getId(), false)).hasSize(1);
        assertThat(favoriteService.getFavorites("fan").heroes()).extracting(Hero::getName)
                .containsExactly("Основной Герой");
        assertThat(heroService.get(main.getId()).getLifeStatus()).isEqualTo(Hero.LifeStatus.ALIVE);
    }

    @Test
    void heroHasCommentsFavoritesAndModeration() throws Exception {
        String page = "/heroes/" + hero("Обсуждаемый Герой").getId();
        mvc.perform(post(page + "/comments").with(csrf()).with(USER).param("text", "Лучший!"))
                .andExpect(redirectedUrl(page + "#comments"));
        mvc.perform(post(page + "/favorite").with(csrf()).with(USER).param("favorite", "true"))
                .andExpect(redirectedUrl(page));
        flushAndClear();
        mvc.perform(get(page).with(USER))
                .andExpect(content().string(containsString("Лучший!")))
                .andExpect(content().string(containsString("Убрать из избранного")));
        mvc.perform(get("/users/fan").with(USER))
                .andExpect(content().string(containsString("Обсуждаемый Герой")));
        mvc.perform(get("/admin/moderation?q=обсуждаемый").with(ADMIN))
                .andExpect(content().string(containsString(page + "#comments")));
    }

    private Hero hero(String name) {
        Hero hero = new Hero();
        hero.setName(name);
        return heroService.add(hero);
    }

    private Long title(String title, HeroRole role, Long hero) {
        AnimeForm form = new AnimeForm();
        form.setTitle(title);
        form.setTotalEpisodes(12);
        form.getHeroes().put(role, List.of(hero));
        return catalogueService.save(null, form).getId();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
