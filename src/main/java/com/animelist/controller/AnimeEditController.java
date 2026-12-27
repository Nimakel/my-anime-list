package com.animelist.controller;

import com.animelist.dto.request.AnimeForm;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.repository.SeriesRepository;
import com.animelist.service.CatalogueService;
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
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
@RequestMapping("/admin/anime")
public class AnimeEditController {
    private final CatalogueService catalogueService;
    private final SeriesRepository seriesRepository;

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

    private String save(Long id, AnimeForm form, BindingResult errors, Model model) {
        if (errors.hasErrors()) {
            return form(id, form, model);
        }
        return "redirect:/anime/" + catalogueService.save(id, form).getId();
    }

    private String form(Long id, AnimeForm form, Model model) {
        model.addAttribute("id", id);
        model.addAttribute("form", form);
        model.addAttribute("kinds", Anime.Kind.values());
        model.addAttribute("statuses", Anime.ReleaseStatus.values());
        model.addAttribute("releaseSeasons", Anime.ReleaseSeason.values());
        model.addAttribute("jobs", AnimeAuthor.Job.values());
        model.addAttribute("allSeries", seriesRepository.findAll(Sort.by("name")));
        return "anime-form";
    }
}
