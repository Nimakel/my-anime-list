package com.animelist.controller;

import com.animelist.dto.request.CatalogueFilter;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.Author;
import com.animelist.model.Studio;
import com.animelist.repository.AuthorRepository;
import com.animelist.repository.StudioRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.CatalogueService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
public class CatalogueController {
    private final CatalogueService catalogueService;
    private final AnimeService animeService;
    private final StudioRepository studioRepository;
    private final AuthorRepository authorRepository;

    @GetMapping("/")
    public String catalogue(@ModelAttribute("filter") CatalogueFilter filter,
                            @RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("result", catalogueService.find(filter, page));
        model.addAttribute("kinds", Anime.Kind.values());
        if (filter.getStudio() != null) {
            model.addAttribute("studio",
                    studioRepository.findById(filter.getStudio()).map(Studio::getName));
        }
        if (filter.getAuthor() != null) {
            model.addAttribute("author",
                    authorRepository.findById(filter.getAuthor()).map(Author::getName));
        }
        return "catalogue";
    }

    @GetMapping("/anime/{id}")
    public String title(@PathVariable Long id, Model model) {
        Anime anime = animeService.get(id);
        model.addAttribute("anime", anime);
        model.addAttribute("studios", anime.getStudios().stream()
                .sorted(Comparator.comparing(Studio::getName)).toList());
        model.addAttribute("authors", anime.getAuthors().stream()
                .sorted(Comparator.comparing(a -> a.getAuthor().getName()))
                .collect(Collectors.groupingBy(AnimeAuthor::getJob, TreeMap::new,
                        Collectors.mapping(AnimeAuthor::getAuthor, Collectors.toList()))));
        model.addAttribute("seasons", anime.getSeries() == null ? List.of()
                : animeService.findAllBySeriesId(anime.getSeries().getId()));
        return "anime";
    }
}
