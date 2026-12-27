package com.animelist.controller;

import com.animelist.dto.request.NewsForm;
import com.animelist.model.NamedEntity;
import com.animelist.model.News;
import com.animelist.repository.AuthorRepository;
import com.animelist.repository.StudioRepository;
import com.animelist.service.ImageService;
import com.animelist.service.NewsService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
@RequestMapping("/admin/news")
public class NewsEditController {
    private final NewsService newsService;
    private final ImageService imageService;
    private final AuthorRepository authorRepository;
    private final StudioRepository studioRepository;

    /** The page of a person opens the form with that person already chosen. */
    @GetMapping("/new")
    public String createForm(@RequestParam(required = false) Long person, Model model) {
        NewsForm form = new NewsForm();
        if (person != null) {
            form.setPeople(List.of(person));
        }
        return form(null, form, model);
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") NewsForm form, BindingResult errors,
                         Model model) {
        return save(null, form, errors, model);
    }

    @GetMapping("/{id}")
    public String editForm(@PathVariable Long id, Model model) {
        return form(id, newsService.getForm(id), model);
    }

    @PostMapping("/{id}")
    public String edit(@PathVariable Long id, @Valid @ModelAttribute("form") NewsForm form,
                       BindingResult errors, Model model) {
        return save(id, form, errors, model);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        newsService.delete(id);
        return "redirect:/news";
    }

    private String save(Long id, NewsForm form, BindingResult errors, Model model) {
        if (errors.hasErrors()) {
            return form(id, form, model);
        }
        return "redirect:/news/" + newsService.save(id, form).getId();
    }

    private String form(Long id, NewsForm form, Model model) {
        model.addAttribute("id", id);
        model.addAttribute("form", form);
        model.addAttribute("people", names(authorRepository.findAllById(form.getPeople())));
        model.addAttribute("studios", names(studioRepository.findAllById(form.getStudios())));
        if (id != null) {
            News news = newsService.get(id);
            model.addAttribute("illustrated", news);
            model.addAttribute("imageSource", imageService.getSource(news));
        }
        return "news-form";
    }

    private Map<Long, String> names(List<? extends NamedEntity> entities) {
        return entities.stream()
                .collect(Collectors.toMap(NamedEntity::getId, NamedEntity::getName));
    }
}
