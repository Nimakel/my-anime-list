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
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.AnimeAuthor.Job;
import com.animelist.model.Author;
import com.animelist.model.PartialDate;
import com.animelist.model.Studio;
import com.animelist.model.User;
import com.animelist.service.AnimeService;
import com.animelist.service.AuthorService;
import com.animelist.service.CatalogueService;
import com.animelist.service.CommentService;
import com.animelist.service.FavoriteService;
import com.animelist.service.StudioService;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PeopleTests {
    private static final RequestPostProcessor USER = user("friend").authorities(() -> "USER");
    private static final RequestPostProcessor ADMIN = user("boss").authorities(() -> "ADMIN");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private AuthorService authorService;
    @Autowired
    private StudioService studioService;
    @Autowired
    private CatalogueService catalogueService;
    @Autowired
    private AnimeService animeService;
    @Autowired
    private CommentService commentService;
    @Autowired
    private FavoriteService favoriteService;

    @Test
    void onePersonIsFoundByAnySpelling() {
        for (String spelling : List.of("Наоко Ямада", "ямада наока", "Naoko Yamada", "山田尚子")) {
            assertThat(authorService.search(spelling)).as(spelling)
                    .first().extracting(Author::getName).isEqualTo("Наоко Ямада");
        }
        assertThat(authorService.search("совершенно другой")).isEmpty();
    }

    @Test
    void personPageShowsEveryWorkWithAllJobs() throws Exception {
        Author person = person("Проверочный Человек");
        anime("Первая работа", person, Job.DIRECTOR, Job.STORYBOARD_ARTIST);
        anime("Вторая работа", person, Job.COMPOSER);
        flushAndClear();

        mvc.perform(get("/people/" + person.getId()).with(USER))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Первая работа")))
                .andExpect(content().string(containsString("Режиссёр")))
                .andExpect(content().string(containsString("Раскадровка")))
                .andExpect(content().string(containsString("Вторая работа")))
                .andExpect(content().string(containsString("Музыка")));
        mvc.perform(get("/people/999999").with(USER)).andExpect(status().isNotFound());
    }

    @Test
    void mainJobIsMostFrequentUnlessAdminChoosesAnother() throws Exception {
        Author person = person("Разносторонний Человек");
        anime("Работа 1", person, Job.DIRECTOR, Job.COMPOSER);
        anime("Работа 2", person, Job.COMPOSER);
        flushAndClear();
        assertThat(authorService.getMainJobs()).containsEntry(person.getId(), Job.COMPOSER);
        mvc.perform(get("/people?q=Разносторонний&job=COMPOSER").with(USER))
                .andExpect(content().string(containsString("Разносторонний Человек")));

        mvc.perform(post("/admin/people/" + person.getId()).with(csrf()).with(ADMIN)
                        .param("name", "Разносторонний Человек").param("mainJob", "DIRECTOR"))
                .andExpect(status().is3xxRedirection());
        flushAndClear();
        mvc.perform(get("/people?q=Разносторонний&job=COMPOSER").with(USER))
                .andExpect(content().string(not(containsString("Разносторонний Человек"))));
        mvc.perform(get("/people/" + person.getId()).with(USER))
                .andExpect(content().string(containsString("Основная роль")))
                .andExpect(content().string(containsString("/people?job=DIRECTOR")));
    }

    @Test
    void newPersonIsLinkedToTitlesInSeveralJobs() throws Exception {
        Long kon = anime("Проверочный К-Он", person("Кто-то Другой"), Job.DIRECTOR).getId();
        Long clannad = anime("Проверочный Кланнад", person("Кто-то Третий"), Job.DIRECTOR).getId();
        mvc.perform(post("/admin/people/new").with(csrf()).with(ADMIN)
                        .param("name", "Новый Многостаночник").param("withWorks", "true")
                        .param("works[DIRECTOR]", kon.toString())
                        .param("works[STORYBOARD_ARTIST]", kon.toString(), clannad.toString())
                        .param("works[EPISODE_DIRECTOR]", clannad.toString()))
                .andExpect(status().is3xxRedirection());
        flushAndClear();

        Long person = authorService.search("Новый Многостаночник").getFirst().getId();
        assertThat(jobs(kon, person))
                .containsExactlyInAnyOrder(Job.DIRECTOR, Job.STORYBOARD_ARTIST);
        assertThat(jobs(clannad, person))
                .containsExactlyInAnyOrder(Job.EPISODE_DIRECTOR, Job.STORYBOARD_ARTIST);
        assertThat(animeService.get(kon).getAuthors()).hasSize(3);
        mvc.perform(get("/anime/" + clannad).with(USER))
                .andExpect(content().string(containsString("Режиссёр серии")))
                .andExpect(content().string(containsString("Новый Многостаночник")));
    }

    @Test
    void titlePickerFindsOtherSpellingsAndWholeSeries() throws Exception {
        for (String spelling : List.of("РеЗеро", "re zero", "Re:Zero")) {
            mvc.perform(get("/admin/anime/search").param("q", spelling).with(ADMIN))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Вся серия")))
                    .andExpect(content().string(containsString("Сезон 4")));
        }
        mvc.perform(get("/admin/anime/search").param("q", "!").with(ADMIN))
                .andExpect(content().json("[]"));
        mvc.perform(get("/admin/anime/search").param("q", "Re:Zero").with(USER))
                .andExpect(status().isForbidden());
    }

    @Test
    void similarNameNeedsConfirmation() throws Exception {
        long before = authorService.search("").size();
        mvc.perform(post("/admin/people/new").with(csrf()).with(ADMIN)
                        .param("name", "Наока Ямада"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Похожие записи уже есть")))
                .andExpect(content().string(containsString("Наоко Ямада")));
        mvc.perform(post("/admin/people/new").with(csrf()).with(ADMIN)
                        .param("name", "наоко ямада").param("different", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Такая запись уже есть")));
        assertThat(authorService.search("")).hasSize((int) before);

        mvc.perform(post("/admin/people/new").with(csrf()).with(ADMIN)
                        .param("name", "Наока Ямада").param("different", "true"))
                .andExpect(status().is3xxRedirection());
        assertThat(authorService.search("")).hasSize((int) before + 1);
    }

    @Test
    void mergeMovesWorksAndNames() throws Exception {
        Author main = person("Основная Запись");
        Author duplicate = person("Дубль Записи");
        Long both = anime("Общая работа", main, Job.DIRECTOR).getId();
        AnimeForm form = catalogueService.getForm(both);
        form.getAuthors().put(Job.DIRECTOR, List.of(main.getId(), duplicate.getId()));
        catalogueService.save(both, form);
        anime("Работа дубля", duplicate, Job.COMPOSER);
        flushAndClear();

        mvc.perform(post("/admin/people/" + duplicate.getId() + "/merge").with(csrf()).with(ADMIN)
                        .param("into", main.getId().toString()))
                .andExpect(redirectedUrl("/people/" + main.getId()));
        flushAndClear();

        assertThat(authorService.get(main.getId()).getAliases()).containsExactly("Дубль Записи");
        assertThat(animeService.findAllByAuthorId(main.getId())).extracting(Anime::getTitle)
                .containsExactlyInAnyOrder("Общая работа", "Работа дубля");
        assertThat(animeService.get(both).getAuthors()).hasSize(1);
        assertThat(entityManager.find(Author.class, duplicate.getId())).isNull();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void mergeOpensItsOwnTransaction() {
        Author main = person("Запись Вне Транзакции");
        Author duplicate = person("Дубль Вне Транзакции");
        try {
            authorService.merge(duplicate.getId(), main.getId());
            assertThat(authorService.get(main.getId()).getAliases())
                    .containsExactly("Дубль Вне Транзакции");
        } finally {
            authorService.search("Вне Транзакции")
                    .forEach(person -> {
                        authorService.setHidden(person.getId(), true);
                        authorService.delete(person.getId());
                    });
        }
    }

    @Test
    void studiosMergeToo() {
        Studio main = studioService.search("Bones").getFirst();
        Studio duplicate = studioService.search("MAPPA").getFirst();
        int works = animeService.findAllByStudioId(duplicate.getId()).size();
        assertThat(works).isPositive();

        studioService.merge(duplicate.getId(), main.getId());

        assertThat(animeService.findAllByStudioId(main.getId())).hasSizeGreaterThan(works);
        assertThat(studioService.search("MAPPA").getFirst().getName()).isEqualTo("Bones");
    }

    @Test
    void onlyAdminEditsAndOnlyHiddenRecordsAreDeleted() throws Exception {
        Author person = person("Нужный Человек");
        anime("Работа", person, Job.DIRECTOR);
        flushAndClear();
        String url = "/admin/people/" + person.getId();
        mvc.perform(get(url).with(USER)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/people/search?q=a").with(USER)).andExpect(status().isForbidden());
        mvc.perform(post(url + "/delete").with(csrf()).with(ADMIN))
                .andExpect(status().isNotFound());
        assertThat(authorService.get(person.getId())).isNotNull();

        authorService.setHidden(person.getId(), true);
        mvc.perform(post(url + "/delete").with(csrf()).with(ADMIN))
                .andExpect(redirectedUrl("/admin/hidden"));
        flushAndClear();
        assertThat(authorService.find(person.getId())).isEmpty();
        assertThat(animeService.search("Работа").getFirst().getAuthors()).isEmpty();
    }

    @Test
    void profileIsSavedAndImpossibleDatesAreExplained() throws Exception {
        String url = "/admin/people/" + person("Нужный Человек").getId();
        mvc.perform(post(url).with(csrf()).with(ADMIN).param("name", "Нужный Человек")
                        .param("birthDate", "31.02.1984"))
                .andExpect(content().string(containsString("Дату пишите так")));
        mvc.perform(post(url).with(csrf()).with(ADMIN).param("name", "Нужный Человек")
                        .param("birthDate", "11.1984").param("deathDate", "1983")
                        .param("activeFrom", "2010").param("activeTo", "2009"))
                .andExpect(content().string(containsString("Дата смерти не может быть раньше")))
                .andExpect(content().string(containsString("Конец активности не может")));

        mvc.perform(post(url).with(csrf()).with(ADMIN).param("name", "Нужный Человек")
                        .param("description", "О человеке").param("birthDate", "28.11.1984")
                        .param("deathDate", "2020").param("activeFrom", "2004"))
                .andExpect(status().is3xxRedirection());
        flushAndClear();
        mvc.perform(get(url.replace("/admin", "")).with(USER))
                .andExpect(content().string(containsString("О человеке")))
                .andExpect(content().string(containsString("28 ноября 1984")))
                .andExpect(content().string(containsString("с 2004")));
    }

    @Test
    void commentsCanBeDeletedByTheirAuthorAndHiddenByAdmin() throws Exception {
        for (String login : List.of("friend", "boss")) {
            User account = new User();
            account.setLogin(login);
            account.setPassword("hash");
            entityManager.persist(account);
        }
        Author person = person("Обсуждаемый Человек");
        String page = "/people/" + person.getId();
        mvc.perform(post(page + "/comments").with(csrf()).with(USER).param("text", " "))
                .andExpect(flash().attributeExists("commentError"));
        mvc.perform(post(page + "/comments").with(csrf()).with(USER).param("text", "<b>Привет</b>"))
                .andExpect(redirectedUrl(page + "#comments"));
        Long id = commentService.findAllByPersonId(person.getId(), true).getFirst().getId();
        mvc.perform(get(page).with(USER))
                .andExpect(content().string(containsString("&lt;b&gt;Привет")));

        mvc.perform(post("/admin/comments/" + id + "/hidden").with(csrf()).with(USER)
                .param("hidden", "true")).andExpect(status().isForbidden());
        mvc.perform(post("/admin/comments/" + id + "/hidden").with(csrf()).with(ADMIN)
                .param("hidden", "true")).andExpect(status().is3xxRedirection());
        mvc.perform(get(page).with(USER)).andExpect(content().string(not(containsString("Привет"))));
        mvc.perform(get(page).with(ADMIN)).andExpect(content().string(containsString("Привет")));

        mvc.perform(post("/comments/" + id + "/delete").with(csrf()).with(ADMIN))
                .andExpect(status().isNotFound());
        mvc.perform(post("/comments/" + id + "/delete").with(csrf()).with(USER))
                .andExpect(status().is3xxRedirection());
        assertThat(commentService.findAllByPersonId(person.getId(), true)).isEmpty();
    }

    @Test
    void mergeKeepsCommentsAndFillsMissingDetails() {
        User account = new User();
        account.setLogin("friend");
        account.setPassword("hash");
        entityManager.persist(account);
        Author main = person("Основная Запись");
        Author duplicate = person("Дубль Записи");
        main.setBirthDate(new PartialDate(1984, null, null));
        duplicate.setBirthDate(new PartialDate(1990, 1, 1));
        duplicate.setDescription("Описание дубля");
        commentService.addToPerson(duplicate.getId(), "friend", "Комментарий", false);
        favoriteService.setFavoritePerson("friend", main.getId(), true);
        favoriteService.setFavoritePerson("friend", duplicate.getId(), true);

        authorService.merge(duplicate.getId(), main.getId());
        flushAndClear();

        Author merged = authorService.get(main.getId());
        assertThat(merged.getBirthDate()).isEqualTo(new PartialDate(1984, null, null));
        assertThat(merged.getDescription()).isEqualTo("Описание дубля");
        assertThat(commentService.findAllByPersonId(main.getId(), false)).hasSize(1);
        assertThat(favoriteService.getFavorites("friend").people()).containsExactly(merged);
    }

    @Test
    void newsSectionIsHiddenUntilAdminShowsIt() throws Exception {
        String id = person("Человек Новостей").getId().toString();
        mvc.perform(get("/people/" + id).with(USER))
                .andExpect(content().string(not(containsString("id=\"news\""))));
        mvc.perform(get("/people/" + id).with(ADMIN))
                .andExpect(content().string(containsString("id=\"news\"")));
        mvc.perform(post("/admin/settings/people-news").with(csrf()).with(ADMIN)
                .param("visible", "true").param("person", id));
        mvc.perform(get("/people/" + id).with(USER))
                .andExpect(content().string(containsString("id=\"news\"")));
    }

    private Author person(String name) {
        Author person = new Author();
        person.setName(name);
        return authorService.add(person);
    }

    private Anime anime(String title, Author person, Job... jobs) {
        AnimeForm form = new AnimeForm();
        form.setTitle(title);
        for (Job job : jobs) {
            form.getAuthors().put(job, List.of(person.getId()));
        }
        return catalogueService.save(null, form);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private List<Job> jobs(Long animeId, Long personId) {
        return animeService.get(animeId).getAuthors().stream()
                .filter(link -> link.getAuthor().getId().equals(personId))
                .map(AnimeAuthor::getJob).toList();
    }
}
