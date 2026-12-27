package com.animelist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import com.animelist.dto.request.AnimeForm;
import com.animelist.dto.response.TopEntry;
import com.animelist.model.Anime;
import com.animelist.model.User;
import com.animelist.service.CatalogueService;
import com.animelist.service.PersonalListService;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TopTests {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PersonalListService listService;
    @Autowired
    private CatalogueService catalogueService;

    /** Rolled back after the test. */
    @BeforeEach
    void removeOtherRatings() {
        entityManager.createQuery("DELETE FROM Rating").executeUpdate();
        for (int i = 0; i < 10; i++) {
            User voter = new User();
            voter.setLogin("voter" + i);
            voter.setPassword("hash");
            entityManager.persist(voter);
        }
    }

    @Test
    void manyGoodScoresBeatOnePerfectScore() throws Exception {
        rate("Одна десятка", 1, 10);
        Long best = rate("Много девяток", 10, 9);
        rate("Слабый тайтл", 5, 3);
        Long unrated = anime("Без оценок");

        List<TopEntry> top = listService.getTop();
        assertThat(top).extracting(entry -> entry.anime().getTitle())
                .containsExactly("Много девяток", "Одна десятка", "Слабый тайтл");
        // The average of all 16 votes is 115 / 16.
        assertThat(top.getFirst().rating()).isCloseTo((90 + 5 * 115 / 16.0) / 15, within(1e-6));
        assertThat(top.getFirst().average()).isEqualTo(9);
        assertThat(top.getFirst().votes()).isEqualTo(10);
        mvc.perform(get("/top").with(user("fan").authorities(() -> "USER")))
                .andExpect(content().string(containsString("Много девяток")))
                .andExpect(content().string(containsString("голосов: 10")));
        mvc.perform(get("/anime/" + best).with(user("fan").authorities(() -> "USER")))
                .andExpect(content().string(containsString(">1 место</a>")));
        mvc.perform(get("/anime/" + unrated).with(user("fan").authorities(() -> "USER")))
                .andExpect(content().string(not(containsString(" место</a>"))));
    }

    @Test
    void topHoldsAtMostHundredTitles() throws Exception {
        mvc.perform(get("/top").with(user("fan").authorities(() -> "USER")))
                .andExpect(content().string(containsString("Оценок пока нет")));
        for (int i = 0; i <= PersonalListService.TOP_SIZE; i++) {
            rate("Тайтл " + i, 1, 7);
        }
        assertThat(listService.getTop()).hasSize(PersonalListService.TOP_SIZE);
    }

    private Long rate(String title, int voters, int score) {
        Long id = anime(title);
        for (int i = 0; i < voters; i++) {
            listService.rate("voter" + i, id, score);
        }
        entityManager.flush();
        return id;
    }

    private Long anime(String title) {
        AnimeForm form = new AnimeForm();
        form.setTitle(title);
        form.setStatus(Anime.ReleaseStatus.FINISHED);
        form.setTotalEpisodes(12);
        form.setReleasedEpisodes(12);
        return catalogueService.save(null, form).getId();
    }
}
