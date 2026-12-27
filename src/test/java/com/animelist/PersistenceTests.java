package com.animelist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.animelist.dto.AnimeAuthorDto;
import com.animelist.dto.request.AnimeRequestDto;
import com.animelist.dto.request.OrderRequestDto;
import com.animelist.dto.request.StudioRequestDto;
import com.animelist.dto.request.UserRequestDto;
import com.animelist.dto.response.AnimeResponseDto;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor.Job;
import com.animelist.model.Author;
import com.animelist.model.Comment;
import com.animelist.model.Order;
import com.animelist.model.Order.ListStatus;
import com.animelist.model.Rating;
import com.animelist.model.Review;
import com.animelist.model.Role.RoleName;
import com.animelist.model.Series;
import com.animelist.model.Studio;
import com.animelist.model.User;
import com.animelist.repository.CommentRepository;
import com.animelist.repository.RatingRepository;
import com.animelist.repository.ReviewRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.AuthorService;
import com.animelist.service.OrderService;
import com.animelist.service.RoleService;
import com.animelist.service.SeriesService;
import com.animelist.service.StudioService;
import com.animelist.service.UserService;
import com.animelist.service.mapper.impl.AnimeMapper;
import com.animelist.service.mapper.impl.OrderMapper;
import com.animelist.service.mapper.impl.StudioMapper;
import com.animelist.service.mapper.impl.UserMapper;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class PersistenceTests {
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private AnimeService animeService;
    @Autowired
    private AuthorService authorService;
    @Autowired
    private StudioService studioService;
    @Autowired
    private SeriesService seriesService;
    @Autowired
    private OrderService orderService;
    @Autowired
    private RoleService roleService;
    @Autowired
    private UserService userService;
    @Autowired
    private RatingRepository ratingRepository;
    @Autowired
    private ReviewRepository reviewRepository;
    @Autowired
    private CommentRepository commentRepository;
    @Autowired
    private AnimeMapper animeMapper;
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private StudioMapper studioMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void sameTitleCanBeInListsOfDifferentUsers() {
        Anime anime = anime("Season 1", null, null);
        User first = user("first");
        User second = user("second");
        order(first, anime);
        order(second, anime);
        flushAndClear();

        List<Order> orders = orderService.getOrdersByUserId(first.getId());

        assertThat(orders).singleElement().satisfies(order -> {
            assertThat(order.getUser().getId()).isEqualTo(first.getId());
            assertThat(order.getStatus()).isEqualTo(ListStatus.WATCHING);
            assertThat(order.getEpisodesWatched()).isEqualTo(3);
            assertThat(order.getNote()).isEqualTo("my note");
            assertThat(order.isNotePublic()).isFalse();
            assertThat(order.getChangesDate()).isNotNull();
        });
    }

    @Test
    void titleCannotBeInOneListTwice() {
        Anime anime = anime("Season 1", null, null);
        User user = user("user");
        order(user, anime);

        assertThatThrownBy(() -> order(user, anime))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void everySeasonHasItsOwnRating() {
        Series series = series();
        Anime second = anime("Season 2", series, 2);
        Anime first = anime("Season 1", series, 1);
        User user = user("user");
        rate(user, first, 9);
        rate(user, second, 6);
        flushAndClear();

        assertThat(animeService.findAllBySeriesId(series.getId()))
                .extracting(Anime::getTitle).containsExactly("Season 1", "Season 2");
        assertThat(ratingRepository.findAll())
                .extracting(Rating::getScore).containsExactlyInAnyOrder(9, 6);
    }

    @Test
    void ratingOutsideOneToTenIsRejected() {
        Anime anime = anime("Season 1", null, null);
        User user = user("user");

        assertThatThrownBy(() -> rate(user, anime, 11))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void reviewAndCommentAreSaved() {
        Anime anime = anime("Season 1", null, null);
        User user = user("user");
        Review review = new Review();
        review.setUser(user);
        review.setAnime(anime);
        review.setType(Review.ReviewType.NEUTRAL);
        review.setTitle("Title");
        review.setText("Text");
        reviewRepository.save(review);
        Comment comment = new Comment();
        comment.setUser(user);
        comment.setAnime(anime);
        comment.setText("Text");
        comment.setSpoiler(true);
        commentRepository.save(comment);
        flushAndClear();

        assertThat(reviewRepository.findById(review.getId()).orElseThrow())
                .satisfies(saved -> {
                    assertThat(saved.getType()).isEqualTo(Review.ReviewType.NEUTRAL);
                    assertThat(saved.getCreatedAt()).isNotNull();
                });
        assertThat(commentRepository.findById(comment.getId()).orElseThrow())
                .satisfies(saved -> {
                    assertThat(saved.isSpoiler()).isTrue();
                    assertThat(saved.isHidden()).isFalse();
                });
    }

    @Test
    void animeKeepsStudiosAndAuthorsWithTheirJobs() {
        Author author = new Author();
        author.setName("Author");
        authorService.add(author);
        StudioRequestDto studioDto = new StudioRequestDto();
        studioDto.setName("Studio");
        Studio studio = studioService.add(studioMapper.mapToModel(studioDto));
        AnimeRequestDto request = animeRequest("Season 1");
        request.setAuthors(List.of(new AnimeAuthorDto(author.getId(), Job.DIRECTOR),
                new AnimeAuthorDto(author.getId(), Job.SCREENWRITER)));
        request.setStudioIds(List.of(studio.getId()));
        Anime anime = animeMapper.mapToModel(request);
        anime.getExternalIds().put("anilist", "test-1");
        Long id = animeService.add(anime).getId();
        flushAndClear();

        AnimeResponseDto response = animeMapper.mapToDto(animeService.get(id));

        assertThat(response.getAuthors()).containsExactlyInAnyOrderElementsOf(request.getAuthors());
        assertThat(response.getStudioIds()).containsExactly(studio.getId());
        assertThat(response.getTotalEpisodes()).isEqualTo(12);
        assertThat(response.getEpisodeMinutes()).isEqualTo(24);
        assertThat(animeService.get(id).getExternalIds()).containsEntry("anilist", "test-1");
        assertThat(studioService.get(studio.getId()).getName()).isEqualTo("Studio");
        assertThat(animeService.findAllByAuthorId(author.getId())).hasSize(1);
        assertThat(animeService.findAllByStudioId(studio.getId())).hasSize(1);
    }

    @Test
    void updateIsSaved() {
        Anime anime = anime("Season 1", null, null);
        Order order = order(user("user"), anime);
        flushAndClear();
        Order changes = new Order();
        changes.setAnime(anime);
        changes.setStatus(ListStatus.COMPLETED);
        changes.setEpisodesWatched(12);

        orderService.update(order.getId(), changes);
        flushAndClear();

        assertThat(orderService.findById(order.getId()).orElseThrow().getStatus())
                .isEqualTo(ListStatus.COMPLETED);
    }

    @Test
    void newUserHasHashedPasswordAndUserRole() {
        User saved = user("somebody");
        flushAndClear();

        User found = userService.findByLogin("somebody").orElseThrow();

        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(passwordEncoder.matches("password", found.getPassword())).isTrue();
        assertThat(found.getRoles()).extracting("roleName").containsExactly(RoleName.USER);
        assertThat(userService.findByRole(roleService.getByName(RoleName.USER)))
                .extracting(User::getLogin).containsExactly("somebody");
        assertThat(userService.findByRole(roleService.getByName(RoleName.ADMIN))).isEmpty();
    }

    private User user(String login) {
        UserRequestDto request = new UserRequestDto();
        request.setLogin(login);
        request.setPassword("password");
        request.setRepeatPassword("password");
        return userService.add(userMapper.mapToModel(request));
    }

    private Series series() {
        Series series = new Series();
        series.setName("Series");
        return seriesService.add(series);
    }

    private AnimeRequestDto animeRequest(String title) {
        AnimeRequestDto request = new AnimeRequestDto();
        request.setTitle(title);
        request.setKind(Anime.Kind.TV);
        request.setStatus(Anime.ReleaseStatus.FINISHED);
        request.setTotalEpisodes(12);
        request.setReleasedEpisodes(12);
        request.setEpisodeMinutes(24);
        request.setAuthors(List.of());
        request.setStudioIds(List.of());
        return request;
    }

    private Anime anime(String title, Series series, Integer position) {
        AnimeRequestDto request = animeRequest(title);
        if (series != null) {
            request.setSeriesId(series.getId());
            request.setSeriesPosition(position);
        }
        return animeService.add(animeMapper.mapToModel(request));
    }

    private Order order(User user, Anime anime) {
        OrderRequestDto request = new OrderRequestDto();
        request.setAnimeId(anime.getId());
        request.setStatus(ListStatus.WATCHING);
        request.setEpisodesWatched(3);
        request.setNote("my note");
        Order order = orderMapper.mapToModel(request);
        order.setUser(user);
        return orderService.add(order);
    }

    private void rate(User user, Anime anime, int score) {
        Rating rating = new Rating();
        rating.setUser(user);
        rating.setAnime(anime);
        rating.setScore(score);
        ratingRepository.save(rating);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
