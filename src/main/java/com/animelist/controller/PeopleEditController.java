package com.animelist.controller;

import com.animelist.dto.request.PersonForm;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.Author;
import com.animelist.service.AuthorService;
import com.animelist.service.ImageService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/people")
public class PeopleEditController extends NameEditController<Author, PersonForm> {
    public PeopleEditController(AuthorService authorService, ImageService imageService) {
        super(authorService, imageService, new Section("/admin/people", "/people/", "/people", "Новый человек",
                "Изменить страницу человека", "Имя", "Это другой человек", "people"));
    }

    @ModelAttribute("jobs")
    public AnimeAuthor.Job[] jobs() {
        return AnimeAuthor.Job.values();
    }
}
