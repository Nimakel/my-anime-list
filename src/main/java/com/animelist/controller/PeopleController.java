package com.animelist.controller;

import com.animelist.lib.Access;
import com.animelist.lib.ListPage;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.Author;
import com.animelist.model.SiteSettings;
import com.animelist.repository.SiteSettingsRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.AuthorService;
import com.animelist.service.CommentService;
import com.animelist.service.FavoriteService;
import com.animelist.service.ImageService;
import com.animelist.service.NewsService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
@RequestMapping("/people")
public class PeopleController {
    private static final int NEWS_ON_PAGE = 5;
    private final AuthorService authorService;
    private final AnimeService animeService;
    private final CommentService commentService;
    private final FavoriteService favoriteService;
    private final ImageService imageService;
    private final NewsService newsService;
    private final SiteSettingsRepository settingsRepository;

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) AnimeAuthor.Job job,
                       @RequestParam(defaultValue = "1") int page, Model model) {
        Map<Long, AnimeAuthor.Job> mainJobs = authorService.getMainJobs();
        model.addAttribute("q", q);
        model.addAttribute("job", job);
        model.addAttribute("jobs", AnimeAuthor.Job.values());
        model.addAttribute("mainJobs", mainJobs);
        model.addAttribute("titleCounts", authorService.countTitles());
        model.addAttribute("result", ListPage.of(authorService.search(q).stream()
                .filter(person -> !person.isHidden()
                        && (job == null || mainJobs.get(person.getId()) == job)).toList(), page));
        return "people";
    }

    @GetMapping("/{id}")
    public String person(@PathVariable Long id, Authentication user, Model model) {
        model.addAttribute("newsVisible",
                settingsRepository.findById(SiteSettings.ID).orElseThrow().isPeopleNewsVisible());
        model.addAttribute("news", newsService.find(false, id, null, 1, NEWS_ON_PAGE));
        model.addAttribute("favorite", favoriteService.isFavoritePerson(user.getName(), id));
        model.addAttribute("comments", commentService.findAllByPersonId(id, Access.isAdmin(user)));
        Author person = authorService.get(id);
        model.addAttribute("person", person);
        model.addAttribute("imageSource", imageService.getSource(person));
        model.addAttribute("mainJob", authorService.getMainJobs().get(id));
        model.addAttribute("works", animeService.findAllByAuthorId(id).stream()
                .filter(anime -> !anime.isHidden())
                .sorted(Comparator.comparing(Anime::getReleaseYear,
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Anime::getTitle))
                .map(anime -> new Work(anime, jobs(anime, id))).toList());
        return "person";
    }

    private List<AnimeAuthor.Job> jobs(Anime anime, Long personId) {
        return anime.getAuthors().stream()
                .filter(author -> author.getAuthor().getId().equals(personId))
                .map(AnimeAuthor::getJob).sorted().toList();
    }

    public record Work(Anime anime, List<AnimeAuthor.Job> jobs) {
    }
}
