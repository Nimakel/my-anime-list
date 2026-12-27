package com.animelist.controller;

import com.animelist.dto.request.AnimeForm;
import com.animelist.dto.request.RecordExtras;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.AnimeHero;
import com.animelist.model.Genre;
import com.animelist.model.NamedEntity;
import com.animelist.repository.AuthorRepository;
import com.animelist.repository.HeroRepository;
import com.animelist.repository.SeriesRepository;
import com.animelist.repository.StudioRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.CatalogueService;
import com.animelist.service.ImageService.Picture;
import com.animelist.service.ImageService.Subject;
import com.animelist.service.ImageService;
import jakarta.servlet.http.HttpSession;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
@RequestMapping("/admin/anime")
public class AnimeEditController {
    private static final int SUGGESTIONS = 15;
    private static final int SERIES_SUGGESTIONS = 2;
    private final CatalogueService catalogueService;
    private final AnimeService animeService;
    private final ImageService imageService;
    private final PictureDrafts drafts;
    private final SeriesRepository seriesRepository;
    private final AuthorRepository authorRepository;
    private final HeroRepository heroRepository;
    private final StudioRepository studioRepository;

    /**
     * One option of the picker.
     *
     * @param items what is chosen together, null for a single title
     */
    public record Suggestion(Long id, String name, List<String> aliases, List<Suggestion> items) {
    }

    /** Finds titles, and offers whole series when several of their titles are found. */
    @GetMapping("/search")
    @ResponseBody
    public List<Suggestion> search(@RequestParam String q) {
        List<Anime> found = animeService.search(q);
        List<Suggestion> result = new ArrayList<>();
        found.stream().map(Anime::getSeries).filter(Objects::nonNull).distinct()
                .limit(SERIES_SUGGESTIONS).forEach(series -> {
                    List<Suggestion> titles = animeService.findAllBySeriesId(series.getId())
                            .stream().map(this::suggestion).toList();
                    if (titles.size() > 1) {
                        result.add(new Suggestion(null, "Вся серия «" + series.getName()
                                + "», тайтлов: " + titles.size(), List.of(), titles));
                    }
                });
        found.stream().limit(SUGGESTIONS).map(this::suggestion).forEach(result::add);
        return result;
    }

    @GetMapping("/new")
    public String createForm(@RequestParam(required = false) String name, Model model) {
        AnimeForm form = new AnimeForm();
        form.setTitle(name);
        return form(null, form, model);
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") AnimeForm form, BindingResult errors,
                         @ModelAttribute("extras") RecordExtras extras, HttpSession session,
                         Model model) {
        Picture picture = drafts.read(extras, errors, session);
        if (errors.hasErrors()) {
            drafts.keep(picture, extras, session, model);
            return form(null, form, model);
        }
        Long id = catalogueService.save(null, form).getId();
        if (picture != null) {
            imageService.save(Subject.ANIME, id, picture);
        }
        if (extras.isHidden()) {
            animeService.setHidden(id, true);
        }
        drafts.forget(extras, session);
        return "redirect:/anime/" + id;
    }

    @GetMapping("/{id}")
    public String editForm(@PathVariable Long id, Model model) {
        return form(id, catalogueService.getForm(id), model);
    }

    @PostMapping("/{id}")
    public String edit(@PathVariable Long id, @Valid @ModelAttribute("form") AnimeForm form,
                       BindingResult errors, Model model) {
        if (errors.hasErrors()) {
            return form(id, form, model);
        }
        catalogueService.save(id, form);
        return "redirect:/anime/" + id;
    }

    @PostMapping("/{id}/hidden")
    public String setHidden(@PathVariable Long id, @RequestParam boolean hidden,
                            @RequestParam(defaultValue = "false") boolean list) {
        animeService.setHidden(id, hidden);
        return "redirect:" + (list ? HiddenController.PATH : "/anime/" + id);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        animeService.delete(id);
        return "redirect:" + HiddenController.PATH;
    }

    private String form(Long id, AnimeForm form, Model model) {
        model.addAttribute("id", id);
        model.addAttribute("form", form);
        if (id != null) {
            Anime anime = animeService.get(id);
            model.addAttribute("illustrated", anime);
            model.addAttribute("imageSource", imageService.getSource(anime));
            model.addAttribute("userContent", animeService.countUserContent(id));
        } else if (!model.containsAttribute("extras")) {
            model.addAttribute("extras", new RecordExtras());
        }
        model.addAttribute("kinds", Anime.Kind.values());
        model.addAttribute("genres", Genre.ALL);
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

    private Suggestion suggestion(Anime anime) {
        String about = anime.getKind().getLabel()
                + (anime.getReleaseYear() == null ? "" : " " + anime.getReleaseYear());
        return new Suggestion(anime.getId(), anime.getTitle(),
                Stream.of(anime.isHidden() ? "скрыто" : null, about, anime.getTitleOriginal())
                        .filter(Objects::nonNull).toList(), null);
    }

    private Map<Long, String> names(List<? extends NamedEntity> entities) {
        return entities.stream()
                .collect(Collectors.toMap(NamedEntity::getId, NamedEntity::getName));
    }
}
