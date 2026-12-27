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

import com.animelist.dto.request.NewsForm;
import com.animelist.model.Author;
import com.animelist.model.News;
import com.animelist.model.Studio;
import com.animelist.service.AuthorService;
import com.animelist.service.NewsService;
import com.animelist.service.StudioService;
import jakarta.persistence.EntityManager;
import java.time.Instant;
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
class NewsTests {
    private static final RequestPostProcessor ADMIN = user("boss").authorities(() -> "ADMIN");
    private static final RequestPostProcessor USER = user("fan").authorities(() -> "USER");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private NewsService newsService;
    @Autowired
    private AuthorService authorService;
    @Autowired
    private StudioService studioService;
    private Author person;
    private Studio studio;

    @BeforeEach
    void createSubjects() {
        person = person("Герой Новости");
        studio = studio("Студия Из Новости");
    }

    @Test
    void newsIsShownWithEverythingItIsAbout() throws Exception {
        mvc.perform(post("/admin/news/new").with(csrf()).with(USER)
                .param("title", "Чужая").param("text", "Текст")).andExpect(status().isForbidden());
        mvc.perform(post("/admin/news/new").with(csrf()).with(ADMIN).param("title", " "))
                .andExpect(content().string(containsString("Укажите заголовок")))
                .andExpect(content().string(containsString("Напишите текст")));
        mvc.perform(post("/admin/news/new").with(csrf()).with(ADMIN)
                        .param("title", "Новый <b>фильм</b>").param("text", "Подробности")
                        .param("published", "true").param("people", person.getId().toString())
                        .param("studios", studio.getId().toString()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/admin/settings/people-news").with(csrf()).with(ADMIN)
                .param("visible", "true").param("person", person.getId().toString()));
        flushAndClear();

        Long id = newsService.find(false, person.getId(), null, 1, 10).getContent()
                .getFirst().getId();
        mvc.perform(get("/news/" + id).with(USER))
                .andExpect(content().string(containsString("Новый &lt;b&gt;фильм&lt;/b&gt;")))
                .andExpect(content().string(containsString("Герой Новости")))
                .andExpect(content().string(containsString("Студия Из Новости")));
        for (String url : new String[] {"/news", "/people/" + person.getId(),
                "/news?studio=" + studio.getId()}) {
            mvc.perform(get(url).with(USER))
                    .andExpect(content().string(containsString("/news/" + id)));
        }
        mvc.perform(get("/catalogue?studio=" + studio.getId()).with(USER))
                .andExpect(content().string(containsString("Новости студии")));
        mvc.perform(get("/news?person=" + person("Другой").getId()).with(USER))
                .andExpect(content().string(containsString("Новостей пока нет")));
    }

    @Test
    void draftIsSeenOnlyByAdmin() throws Exception {
        News draft = save(null, "Черновая запись", false);
        String page = "/news/" + draft.getId();
        mvc.perform(get(page).with(USER)).andExpect(status().isNotFound());
        mvc.perform(get("/news").with(USER))
                .andExpect(content().string(not(containsString("Черновая запись"))));
        mvc.perform(get("/news").with(ADMIN))
                .andExpect(content().string(containsString("Черновая запись")));

        Instant published = save(draft.getId(), "Готовая запись", true).getPublishedAt();
        assertThat(published).isNotNull();
        assertThat(save(draft.getId(), "Правка", true).getPublishedAt()).isEqualTo(published);
        mvc.perform(get(page).with(USER)).andExpect(status().isOk());

        mvc.perform(post("/admin" + page + "/delete").with(csrf()).with(ADMIN))
                .andExpect(redirectedUrl("/news"));
        flushAndClear();
        mvc.perform(get(page).with(ADMIN)).andExpect(status().isNotFound());
        assertThat(authorService.get(person.getId())).isNotNull();
    }

    @Test
    void mergeKeepsNewsAndDeletionKeepsTheArticle() {
        Long id = save(null, "О двойниках", true).getId();
        Author mainPerson = person("Главная Запись");
        Studio mainStudio = studio("Главная Студия");
        flushAndClear();
        authorService.merge(person.getId(), mainPerson.getId());
        studioService.merge(studio.getId(), mainStudio.getId());
        flushAndClear();
        assertThat(newsService.get(id).getPeople()).extracting(Author::getId)
                .containsExactly(mainPerson.getId());
        assertThat(newsService.get(id).getStudios()).extracting(Studio::getId)
                .containsExactly(mainStudio.getId());
        flushAndClear();

        authorService.setHidden(mainPerson.getId(), true);
        authorService.delete(mainPerson.getId());
        flushAndClear();
        assertThat(newsService.get(id).getPeople()).isEmpty();
    }

    private News save(Long id, String title, boolean published) {
        NewsForm form = new NewsForm();
        form.setTitle(title);
        form.setText("Текст новости");
        form.setPublished(published);
        form.setPeople(List.of(person.getId()));
        form.setStudios(List.of(studio.getId()));
        return newsService.save(id, form);
    }

    private Author person(String name) {
        Author result = new Author();
        result.setName(name);
        return authorService.add(result);
    }

    private Studio studio(String name) {
        Studio result = new Studio();
        result.setName(name);
        return studioService.add(result);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
