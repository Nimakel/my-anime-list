package com.animelist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.animelist.migration.V15__Photos_and_logos;
import com.animelist.model.Anime;
import com.animelist.model.Author;
import com.animelist.model.Studio;
import com.animelist.repository.AnimeRepository;
import com.animelist.service.AuthorService;
import com.animelist.service.StudioService;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.sql.Connection;
import java.util.Map;
import org.flywaydb.core.api.configuration.Configuration;
import org.flywaydb.core.api.migration.Context;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/** Photos and logos of the starting catalogue, and the places that show them. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PictureTests {
    private static final RequestPostProcessor ADMIN = user("boss").authorities(() -> "ADMIN");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private AuthorService authorService;
    @Autowired
    private StudioService studioService;
    @Autowired
    private AnimeRepository animeRepository;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void listsAndTitlePagesShowPhotosAndLogos() throws Exception {
        Author person = authorService.search("Хаяо Миядзаки").getFirst();
        Studio studio = studioService.search("Studio Ghibli").getFirst();
        Anime anime = animeRepository.findAll().stream()
                .filter(a -> a.getStudios().contains(studio)
                        && a.getAuthors().stream().anyMatch(link ->
                        link.getAuthor().getId().equals(person.getId())))
                .findFirst().orElseThrow();
        String photo = "/images/" + person.getImageId() + "\"";
        String logo = "/images/" + studio.getImageId() + "\"";

        shows("/people?q=Миядзаки", photo);
        shows("/admin/studios?q=Ghibli", logo);
        shows("/anime/" + anime.getId(), photo);
        shows("/anime/" + anime.getId(), logo);
        shows("/people/" + person.getId(), "href=\"https://commons.wikimedia.org/wiki/File:");
    }

    @Test
    void listsAreSplitIntoPages() throws Exception {
        shows("/people", "Страница 1 из");
        shows("/people?page=2", "Страница 2 из");
        shows("/people?page=100000", "Найдено: ");
    }

    @Test
    void uploadedPictureIsNotReplaced() {
        Author changed = authorService.search("Хаяо Миядзаки").getFirst();
        Author withoutPhoto = authorService.search("Хидэаки Анно").getFirst();
        Long uploaded = jdbc.queryForObject("INSERT INTO images (content_type, data, created_at) "
                + "VALUES ('image/png', 'x', now()) RETURNING id", Long.class);
        jdbc.update("UPDATE authors SET image_id = ? WHERE id = ?", uploaded, changed.getId());
        jdbc.update("UPDATE authors SET image_id = NULL WHERE id = ?", withoutPhoto.getId());

        jdbc.execute((ConnectionCallback<Void>) connection -> {
            try {
                new V15__Photos_and_logos().migrate(new Context() {
                    @Override
                    public Configuration getConfiguration() {
                        return null;
                    }

                    @Override
                    public Connection getConnection() {
                        return connection;
                    }
                });
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return null;
        });

        assertThat(imageOf(changed)).isEqualTo(uploaded);
        assertThat(imageOf(withoutPhoto)).isNotNull();
    }

    private Object imageOf(Author person) {
        Map<String, Object> row = jdbc.queryForMap(
                "SELECT image_id FROM authors WHERE id = ?", person.getId());
        return row.get("image_id");
    }

    private void shows(String url, String text) throws Exception {
        mvc.perform(get(url).with(ADMIN)).andExpect(status().isOk())
                .andExpect(content().string(containsString(text)));
    }
}
