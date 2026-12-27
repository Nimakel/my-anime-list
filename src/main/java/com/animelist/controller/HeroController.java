package com.animelist.controller;

import com.animelist.lib.Access;
import com.animelist.lib.ListPage;
import com.animelist.model.Anime;
import com.animelist.model.AnimeHero;
import com.animelist.model.Hero;
import com.animelist.service.AnimeService;
import com.animelist.service.CommentService;
import com.animelist.service.FavoriteService;
import com.animelist.service.HeroService;
import com.animelist.service.ImageService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
@RequestMapping("/heroes")
public class HeroController {
    private final HeroService heroService;
    private final AnimeService animeService;
    private final CommentService commentService;
    private final FavoriteService favoriteService;
    private final ImageService imageService;

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) Long anime,
                       @RequestParam(defaultValue = "1") int page, Model model) {
        // In a chosen title the role says more than the name of the title.
        Map<Long, String> notes = anime == null ? heroService.getTitles()
                : heroService.getRoles(anime).entrySet().stream().collect(
                        Collectors.toMap(Map.Entry::getKey, role -> role.getValue().getLabel()));
        model.addAttribute("q", q);
        model.addAttribute("anime", anime);
        model.addAttribute("allTitles", animeService.findAllWithHeroes());
        model.addAttribute("notes", notes);
        model.addAttribute("result", ListPage.of(heroService.search(q).stream()
                .filter(hero -> !hero.isHidden()
                        && (anime == null || notes.containsKey(hero.getId()))).toList(), page));
        return "heroes";
    }

    @GetMapping("/{id}")
    public String hero(@PathVariable Long id, Authentication user, Model model) {
        Hero hero = heroService.get(id);
        model.addAttribute("hero", hero);
        model.addAttribute("imageSource", imageService.getSource(hero));
        model.addAttribute("favorite", favoriteService.isFavoriteHero(user.getName(), id));
        model.addAttribute("comments", commentService.findAllByHeroId(id, Access.isAdmin(user)));
        model.addAttribute("appearances", animeService.findAllByHeroId(id).stream()
                .filter(anime -> !anime.isHidden())
                .sorted(Comparator.comparing(Anime::getReleaseYear,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Anime::getTitle))
                .map(anime -> new Appearance(anime, role(anime, id))).toList());
        return "hero";
    }

    private AnimeHero.HeroRole role(Anime anime, Long heroId) {
        return anime.getHeroes().stream()
                .filter(link -> link.getHero().getId().equals(heroId))
                .map(AnimeHero::getRole).findFirst().orElseThrow();
    }

    public record Appearance(Anime anime, AnimeHero.HeroRole role) {
    }
}
