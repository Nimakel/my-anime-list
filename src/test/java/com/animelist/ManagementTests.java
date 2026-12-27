package com.animelist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.animelist.dto.request.AnimeForm;
import com.animelist.dto.request.ReviewForm;
import com.animelist.exception.ImageException;
import com.animelist.exception.NotFoundException;
import com.animelist.lib.PictureReader;
import com.animelist.model.Anime;
import com.animelist.model.Author;
import com.animelist.model.Order;
import com.animelist.model.Review;
import com.animelist.model.User;
import com.animelist.repository.ImageRepository;
import com.animelist.repository.SeriesRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.AuthorService;
import com.animelist.service.CatalogueService;
import com.animelist.service.CommentService;
import com.animelist.service.FavoriteService;
import com.animelist.service.HeroService;
import com.animelist.service.ImageService;
import com.animelist.service.ImageService.Subject;
import com.animelist.service.PersonalListService;
import com.animelist.service.ReviewService;
import com.animelist.service.StudioService;
import jakarta.persistence.EntityManager;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ManagementTests {
    private static final RequestPostProcessor ADMIN = user("boss").authorities(() -> "ADMIN");
    private static final RequestPostProcessor USER = user("fan").authorities(() -> "USER");
    private static final String TINY_WEBP =
            "UklGRiQAAABXRUJQVlA4IBgAAAAwAQCdASoBAAEAAwA0JaQAA3AA/vuUAAA=";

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
    private ImageService imageService;
    @Autowired
    private PersonalListService listService;
    @Autowired
    private ReviewService reviewService;
    @Autowired
    private CommentService commentService;
    @Autowired
    private FavoriteService favoriteService;
    @Autowired
    private ImageRepository imageRepository;
    @Autowired
    private SeriesRepository seriesRepository;

    @BeforeEach
    void createUser() {
        User account = new User();
        account.setLogin("fan");
        account.setPassword("hash");
        entityManager.persist(account);
    }

    @Test
    void picturesAreShrunkAndKeepTransparency() throws IOException {
        PictureReader.Picture photo = PictureReader.read(
                picture(3000, 1500, BufferedImage.TYPE_INT_RGB, "jpg"));
        assertThat(photo.contentType()).isEqualTo("image/jpeg");
        BufferedImage result = ImageIO.read(new ByteArrayInputStream(photo.data()));
        assertThat(result.getWidth()).isEqualTo(1000);
        assertThat(result.getHeight()).isEqualTo(500);

        PictureReader.Picture logo = PictureReader.read(
                picture(40, 20, BufferedImage.TYPE_INT_ARGB, "png"));
        assertThat(logo.contentType()).isEqualTo("image/png");
        assertThat(ImageIO.read(new ByteArrayInputStream(logo.data())).getWidth()).isEqualTo(40);

        assertThat(ImageIO.read(new ByteArrayInputStream(PictureReader.read(
                picture(2000, 1000, BufferedImage.TYPE_INT_ARGB, "png")).data())).getWidth())
                .isEqualTo(500);

        BufferedImage opaque = new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB);
        opaque.setRGB(0, 0, 20, 20, IntStream.generate(() -> 0xFF336699).limit(400).toArray(), 0, 20);
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        ImageIO.write(opaque, "png", file);
        assertThat(PictureReader.read(file.toByteArray()).contentType()).isEqualTo("image/jpeg");

        assertThat(PictureReader.read(Base64.getDecoder().decode(TINY_WEBP)).data()).isNotEmpty();
        assertThatThrownBy(() -> PictureReader.read("<svg onload='x()'/>".getBytes()))
                .isInstanceOf(ImageException.class);
    }

    @Test
    void newPictureReplacesTheOldOne() throws Exception {
        Long id = anime("Тайтл с картинкой", null);
        String url = "/admin/anime/" + id + "/image";
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png",
                picture(30, 40, BufferedImage.TYPE_INT_RGB, "png"));

        mvc.perform(multipart(url).file(file).with(csrf()).with(USER))
                .andExpect(status().isForbidden());
        mvc.perform(multipart(url).file(file).param("source", "Автор снимка").with(csrf()).with(ADMIN))
                .andExpect(redirectedUrl("/admin/anime/" + id + "#image"));
        Long first = animeService.get(id).getImageId();
        mvc.perform(get("/images/" + first).with(USER))
                .andExpect(content().contentType("image/jpeg"));
        mvc.perform(get("/images/" + first)).andExpect(status().is3xxRedirection());
        mvc.perform(get("/anime/" + id).with(USER))
                .andExpect(content().string(containsString("/images/" + first)))
                .andExpect(content().string(containsString("Автор снимка")));

        mvc.perform(multipart(url).file(file).with(csrf()).with(ADMIN));
        flushAndClear();
        assertThat(animeService.get(id).getImageId()).isNotNull().isNotEqualTo(first);
        assertThat(imageRepository.existsById(first)).isFalse();

        mvc.perform(multipart(url).file(new MockMultipartFile("file", "a.png", "image/png",
                        "не картинка".getBytes())).with(csrf()).with(ADMIN))
                .andExpect(flash().attributeExists("imageError"));
        mvc.perform(post(url + "/delete").with(csrf()).with(ADMIN));
        assertThat(animeService.get(id).getImageId()).isNull();
    }

    @Test
    void newRecordsAreSavedWithAPictureAtOnce() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png",
                picture(20, 10, BufferedImage.TYPE_INT_RGB, "png"));
        mvc.perform(get("/admin/anime/new").with(ADMIN))
                .andExpect(content().string(containsString("multipart/form-data")))
                .andExpect(content().string(containsString("name=\"file\"")));
        mvc.perform(multipart("/admin/anime/new").file(file).with(csrf()).with(ADMIN)
                .param("title", "Тайтл с картинкой").param("source", "Автор")
                .param("hidden", "true")).andExpect(status().is3xxRedirection());
        flushAndClear();
        Anime title = animeService.search("Тайтл с картинкой").getFirst();
        assertThat(imageService.getSource(title)).isEqualTo("Автор");
        assertThat(title.isHidden()).isTrue();

        for (String kind : List.of("people", "heroes", "studios")) {
            mvc.perform(multipart("/admin/" + kind + "/new").file(file).with(csrf()).with(ADMIN)
                    .param("name", "Новичок Скартинкой")).andExpect(status().is3xxRedirection());
        }
        flushAndClear();
        assertThat(authorService.search("Новичок Скартинкой").getFirst().getImageId()).isNotNull();
        assertThat(heroService.search("Новичок Скартинкой").getFirst().getImageId()).isNotNull();
        assertThat(studioService.search("Новичок Скартинкой").getFirst().getImageId()).isNotNull();
    }

    @Test
    void pictureOfANewRecordSurvivesAMistakeInTheForm() throws Exception {
        String url = "/admin/people/new";
        mvc.perform(multipart(url).file(new MockMultipartFile("file", "a.png", "image/png",
                        "не картинка".getBytes())).with(csrf()).with(ADMIN)
                        .param("name", "Забывчивый Человек"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("role=\"alert\"")));
        assertThat(authorService.isNameTaken(null, "Забывчивый Человек")).isFalse();

        MockHttpSession session = new MockHttpSession();
        String page = mvc.perform(multipart(url).file(new MockMultipartFile("file", "a.png",
                        "image/png", picture(20, 10, BufferedImage.TYPE_INT_RGB, "png")))
                        .session(session).with(csrf()).with(ADMIN).param("name", ""))
                .andExpect(content().string(containsString("Изображение уже загружено")))
                .andReturn().getResponse().getContentAsString();
        Matcher draft = Pattern.compile("name=\"draft\" value=\"([^\"]+)\"").matcher(page);
        assertThat(draft.find()).isTrue();
        mvc.perform(multipart(url).file(new MockMultipartFile("file", new byte[0]))
                        .session(session).with(csrf()).with(ADMIN)
                        .param("name", "Забывчивый Человек").param("draft", draft.group(1)))
                .andExpect(status().is3xxRedirection());
        flushAndClear();
        assertThat(authorService.search("Забывчивый Человек").getFirst().getImageId()).isNotNull();
    }

    @Test
    void mergeKeepsThePictureOfTheDuplicate() throws IOException {
        Author main = person("Основная Запись");
        Author duplicate = person("Запись Двойник");
        byte[] file = picture(10, 10, BufferedImage.TYPE_INT_RGB, "png");
        imageService.save(Subject.PEOPLE, duplicate.getId(), file, null);
        Long image = authorService.get(duplicate.getId()).getImageId();

        authorService.merge(duplicate.getId(), main.getId());
        flushAndClear();
        assertThat(authorService.get(main.getId()).getImageId()).isEqualTo(image);

        Author another = person("Ещё Двойник");
        imageService.save(Subject.PEOPLE, another.getId(), file, null);
        Long extra = authorService.get(another.getId()).getImageId();
        authorService.merge(another.getId(), main.getId());
        flushAndClear();
        assertThat(authorService.get(main.getId()).getImageId()).isEqualTo(image);
        assertThat(imageRepository.existsById(extra)).isFalse();
    }

    @Test
    void deletedTitleTakesEverythingWithIt() throws Exception {
        Long id = anime("Лишний тайтл", "Лишняя серия");
        imageService.save(Subject.ANIME, id, picture(9, 9, BufferedImage.TYPE_INT_RGB, "png"), "");
        listService.setStatus("fan", id, Order.ListStatus.PLANNED);
        listService.rate("fan", id, 8);
        review(id, "Рецензия");
        commentService.addToTitle(id, "fan", "Комментарий", false);
        favoriteService.setFavoriteTitle("fan", id, true);
        flushAndClear();
        Long image = animeService.get(id).getImageId();
        assertThat(animeService.countUserContent(id))
                .isEqualTo(new AnimeService.UserContent(1, 1, 1, 1));
        entityManager.clear();

        mvc.perform(post("/admin/anime/" + id + "/delete").with(csrf()).with(USER))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/anime/" + id + "/delete").with(csrf()).with(ADMIN))
                .andExpect(status().isNotFound());
        assertThat(animeService.get(id)).isNotNull();
        animeService.setHidden(id, true);
        flushAndClear();
        mvc.perform(get("/admin/anime/" + id).with(ADMIN))
                .andExpect(content().string(containsString("Да, удалить навсегда")));
        mvc.perform(post("/admin/anime/" + id + "/delete").with(csrf()).with(ADMIN))
                .andExpect(redirectedUrl("/admin/hidden"));
        flushAndClear();
        assertThatThrownBy(() -> animeService.get(id)).isInstanceOf(NotFoundException.class);
        assertThat(imageRepository.existsById(image)).isFalse();
        assertThat(seriesRepository.findFirstByNameIgnoreCaseOrderById("Лишняя серия")).isEmpty();
        assertThat(reviewService.findAllByLogin("fan", true)).isEmpty();
        assertThat(favoriteService.getFavorites("fan").isEmpty()).isTrue();
    }

    @Test
    void moderationListsReviewsAndCommentsTogether() throws Exception {
        Long id = anime("Обсуждаемый тайтл", null);
        review(id, "Заголовок рецензии");
        commentService.addToTitle(id, "fan", "Грубый комментарий", false);
        Long comment = commentService.addToPerson(person("Некий Человек").getId(), "fan",
                "О человеке", false).getId();
        entityManager.flush();
        String page = "/admin/moderation";

        mvc.perform(get(page).with(USER)).andExpect(status().isForbidden());
        mvc.perform(get(page + "?q=fan").with(ADMIN))
                .andExpect(content().string(containsString("Заголовок рецензии")))
                .andExpect(content().string(containsString("Грубый комментарий")))
                .andExpect(content().string(containsString("Некий Человек")));
        mvc.perform(get(page + "?kind=COMMENT&q=ГРУБЫЙ").with(ADMIN))
                .andExpect(content().string(containsString("Грубый комментарий")))
                .andExpect(content().string(containsString("Найдено: 1")));

        mvc.perform(post(page + "/COMMENT/" + comment + "/hidden").with(csrf()).with(ADMIN)
                        .param("value", "true").param("kind", "").param("q", "о чём"))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        mvc.perform(get(page + "?hidden=true&q=fan").with(ADMIN))
                .andExpect(content().string(containsString("О человеке")))
                .andExpect(content().string(not(containsString("Грубый комментарий"))));
        Long review = reviewService.findAllByAnimeId(id, true).getFirst().review().getId();
        mvc.perform(post(page + "/REVIEW/" + review + "/delete").with(csrf()).with(ADMIN));
        assertThat(reviewService.findAllByAnimeId(id, true)).isEmpty();
    }

    private void review(Long id, String title) {
        ReviewForm form = new ReviewForm();
        form.setType(Review.ReviewType.NEUTRAL);
        form.setTitle(title);
        form.setText("Текст рецензии подходящей длины. ".repeat(3));
        reviewService.save("fan", id, form);
    }

    private Long anime(String title, String series) {
        AnimeForm form = new AnimeForm();
        form.setTitle(title);
        form.setSeries(series);
        form.setStatus(Anime.ReleaseStatus.FINISHED);
        form.setTotalEpisodes(12);
        return catalogueService.save(null, form).getId();
    }

    private Author person(String name) {
        Author person = new Author();
        person.setName(name);
        return authorService.add(person);
    }

    private byte[] picture(int width, int height, int type, String format) throws IOException {
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, type), format, file);
        return file.toByteArray();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
