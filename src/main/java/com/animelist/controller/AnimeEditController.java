package com.animelist.controller;

import com.animelist.dto.request.AnimeForm;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.AnimeHero;
import com.animelist.model.NamedEntity;
import com.animelist.repository.AuthorRepository;
import com.animelist.repository.HeroRepository;
import com.animelist.repository.SeriesRepository;
import com.animelist.repository.StudioRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.CatalogueService;
import com.animelist.service.ImageService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
@RequestMapping("/admin/anime")
public class AnimeEditController {
    private final CatalogueService catalogueService;
    private final AnimeService animeService;
    private final ImageService imageService;
    private final SeriesRepository seriesRepository;
    private final AuthorRepository authorRepository;
    private final HeroRepository heroRepository;
    private final StudioRepository studioRepository;

    @GetMapping("/new")
    public String createForm(Model model) {
        return form(null, new AnimeForm(), model);
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") AnimeForm form, BindingResult errors,
                         Model model) {
        return save(null, form, errors, model);
    }

    @GetMapping("/{id}")
    public String editForm(@PathVariable Long id, Model model) {
        return form(id, catalogueService.getForm(id), model);
    }

    @PostMapping("/{id}")
    public String edit(@PathVariable Long id, @Valid @ModelAttribute("form") AnimeForm form,
                       BindingResult errors, Model model) {
        return save(id, form, errors, model);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        animeService.delete(id);
        return "redirect:/";
    }

    private String save(Long id, AnimeForm form, BindingResult errors, Model model) {
        if (errors.hasErrors()) {
            return form(id, form, model);
        }
        return "redirect:/anime/" + catalogueService.save(id, form).getId();
    }

    private String form(Long id, AnimeForm form, Model model) {
        model.addAttribute("id", id);
        model.addAttribute("form", form);
        if (id != null) {
            Anime anime = animeService.get(id);
            model.addAttribute("illustrated", anime);
            model.addAttribute("imageSource", imageService.getSource(anime));
            model.addAttribute("userContent", animeService.countUserContent(id));
        }
        model.addAttribute("kinds", Anime.Kind.values());
        model.addAttribute("statuses", Anime.ReleaseStatus.values());
        model.addAttribute("releaseSeasons", Anime.ReleaseSeason.values());
        model.addAttribute("jobs", AnimeAuthor.Job.values());
        // Also names the people and studios when the form comes back with errors.
        model.addAttribute("people", names(authorRepository.findAllById(
                form.getAuthors().values().stream().flatMap(List::stream).distinct().toList())));
        model.addAttribute("roles", AnimeHero.HeroRole.values());
        model.addAttribute("heroes", names(heroRepository.findAllById(
                form.getHeroes().values().stream().flatMap(List::stream).distinct().toList())));
        model.addAttribute("studios", names(studioRepository.findAllById(form.getStudios())));
        model.addAttribute("allSeries", seriesRepository.findAll(Sort.by("name")));
        return "anime-form";
    }

    private Map<Long, String> names(List<? extends NamedEntity> entities) {
        return entities.stream()
                .collect(Collectors.toMap(NamedEntity::getId, NamedEntity::getName));
    }
}
