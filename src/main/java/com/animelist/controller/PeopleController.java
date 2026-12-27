package com.animelist.controller;

import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.Role;
import com.animelist.model.SiteSettings;
import com.animelist.repository.SiteSettingsRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.AuthorService;
import com.animelist.service.CommentService;
import com.animelist.service.FavoriteService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
@RequestMapping("/people")
public class PeopleController {
    private final AuthorService authorService;
    private final AnimeService animeService;
    private final CommentService commentService;
    private final FavoriteService favoriteService;
    private final SiteSettingsRepository settingsRepository;

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) AnimeAuthor.Job job, Model model) {
        Map<Long, AnimeAuthor.Job> mainJobs = authorService.getMainJobs();
        model.addAttribute("q", q);
        model.addAttribute("job", job);
        model.addAttribute("jobs", AnimeAuthor.Job.values());
        model.addAttribute("mainJobs", mainJobs);
        model.addAttribute("people", authorService.search(q).stream()
                .filter(person -> job == null || mainJobs.get(person.getId()) == job).toList());
        return "people";
    }

    @GetMapping("/{id}")
    public String person(@PathVariable Long id, Authentication user, Model model) {
        boolean admin = user.getAuthorities().stream()
                .anyMatch(a -> Role.RoleName.ADMIN.name().equals(a.getAuthority()));
        model.addAttribute("newsVisible",
                settingsRepository.findById(SiteSettings.ID).orElseThrow().isPeopleNewsVisible());
        model.addAttribute("favorite", favoriteService.isFavoritePerson(user.getName(), id));
        model.addAttribute("comments", commentService.findAllByPersonId(id, admin));
        model.addAttribute("maxCommentLength", CommentService.MAX_LENGTH);
        model.addAttribute("dates", DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm")
                .withZone(ZoneId.systemDefault()));
        model.addAttribute("person", authorService.get(id));
        model.addAttribute("mainJob", authorService.getMainJobs().get(id));
        model.addAttribute("works", animeService.findAllByAuthorId(id).stream()
                .sorted(Comparator.comparing(Anime::getReleaseYear,
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Anime::getTitle))
                .map(anime -> new Work(anime, jobs(anime, id))).toList());
        return "person";
    }

    @PostMapping("/{id}/comments")
    public String comment(@PathVariable Long id, @RequestParam String text,
                          @RequestParam(defaultValue = "false") boolean spoiler,
                          Authentication user, Model model) {
        // Browsers send line breaks as two characters but count them as one.
        String comment = text.replace("\r\n", "\n").strip();
        if (comment.isEmpty() || comment.length() > CommentService.MAX_LENGTH) {
            model.addAttribute("commentText", text);
            model.addAttribute("commentError", comment.isEmpty() ? "Напишите комментарий."
                    : "Комментарий: не больше " + CommentService.MAX_LENGTH + " символов.");
            return person(id, user, model);
        }
        commentService.addToPerson(id, user.getName(), comment, spoiler);
        return "redirect:/people/" + id + "#comments";
    }

    private List<AnimeAuthor.Job> jobs(Anime anime, Long personId) {
        return anime.getAuthors().stream()
                .filter(author -> author.getAuthor().getId().equals(personId))
                .map(AnimeAuthor::getJob).sorted().toList();
    }

    public record Work(Anime anime, List<AnimeAuthor.Job> jobs) {
    }
}
