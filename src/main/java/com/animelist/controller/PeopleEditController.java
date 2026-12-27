package com.animelist.controller;

import com.animelist.dto.request.PersonForm;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.Author;
import com.animelist.service.AnimeService;
import com.animelist.service.AuthorService;
import com.animelist.service.ImageService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import java.util.List;

@Controller
@RequestMapping("/admin/people")
public class PeopleEditController extends NameEditController<Author, PersonForm> {
    private final AnimeService animeService;

    public PeopleEditController(AuthorService authorService, ImageService imageService,
                                PictureDrafts drafts, AnimeService animeService) {
        super(authorService, imageService, drafts, new Section("/admin/people", "/people/", "Новый человек",
                "Изменить страницу человека", "Имя", "Это другой человек", "people"));
        this.animeService = animeService;
    }

    @ModelAttribute("jobs")
    public AnimeAuthor.Job[] jobs() {
        return AnimeAuthor.Job.values();
    }

    @Override
    protected void addWorks(PersonForm form, Model model) {
        model.addAttribute("workRoles", AnimeAuthor.Job.values());
        model.addAttribute("workTitles", animeService.getNames(form.getWorks().values().stream()
                .flatMap(List::stream).distinct().toList()));
    }
}
