package com.animelist.controller;

import com.animelist.model.NamedEntity;
import com.animelist.service.AnimeService;
import com.animelist.service.AuthorService;
import com.animelist.service.HeroService;
import com.animelist.service.StudioService;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Everything that only administrators see, in one list.
 */
@RequiredArgsConstructor
@Controller
@RequestMapping(HiddenController.PATH)
public class HiddenController {
    static final String PATH = "/admin/hidden";

    private final AnimeService animeService;
    private final AuthorService authorService;
    private final HeroService heroService;
    private final StudioService studioService;

    @GetMapping
    public String list(@RequestParam(required = false) Kind kind, Model model) {
        Map<Kind, List<Item>> all = new EnumMap<>(Kind.class);
        all.put(Kind.ANIME, animeService.findHidden().stream()
                .map(anime -> new Item(anime.getId(), anime.getTitle(), anime)).toList());
        all.put(Kind.PEOPLE, items(authorService.findHidden()));
        all.put(Kind.HEROES, items(heroService.findHidden()));
        all.put(Kind.STUDIOS, items(studioService.findHidden()));
        model.addAttribute("kind", kind);
        model.addAttribute("all", all);
        model.addAttribute("total", all.values().stream().mapToInt(List::size).sum());
        return "hidden";
    }

    private List<Item> items(List<? extends NamedEntity> entities) {
        return entities.stream()
                .map(entity -> new Item(entity.getId(), entity.getName(), entity)).toList();
    }

    public record Item(Long id, String name, Object entity) {
    }

    @Getter
    @RequiredArgsConstructor
    public enum Kind {
        ANIME("Аниме", "Тайтл", "anime", "/anime/"),
        PEOPLE("Люди", "Человек", "people", "/people/"),
        HEROES("Персонажи", "Персонаж", "heroes", "/heroes/"),
        STUDIOS("Студии", "Студия", "studios", "/catalogue?studio=");

        private final String plural;
        private final String label;
        /** The part of the address in the administrators' section. */
        private final String path;
        private final String publicPath;
    }
}
