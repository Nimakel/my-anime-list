package com.animelist.controller;

import com.animelist.exception.NotFoundException;
import com.animelist.lib.Access;
import com.animelist.model.NamedEntity;
import com.animelist.model.News;
import com.animelist.service.AuthorService;
import com.animelist.service.ImageService;
import com.animelist.service.NewsService;
import com.animelist.service.StudioService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
@RequestMapping("/news")
public class NewsController {
    private static final int PAGE_SIZE = 12;
    private final NewsService newsService;
    private final AuthorService authorService;
    private final StudioService studioService;
    private final ImageService imageService;

    @GetMapping
    public String list(@RequestParam(required = false) Long person,
                       @RequestParam(required = false) Long studio,
                       @RequestParam(defaultValue = "1") int page,
                       Authentication user, Model model) {
        if (!Access.isAdmin(user) && (person != null && authorService.isHidden(person)
                || studio != null && studioService.isHidden(studio))) {
            throw new NotFoundException("News about a hidden record");
        }
        model.addAttribute("person", person == null ? null : authorService.get(person));
        model.addAttribute("studio", studio == null ? null : studioService.get(studio));
        model.addAttribute("result",
                newsService.find(Access.isAdmin(user), person, studio, page, PAGE_SIZE));
        return "news";
    }

    @GetMapping("/{id}")
    public String article(@PathVariable Long id, Authentication user, Model model) {
        News news = newsService.get(id);
        if (news.getPublishedAt() == null && !Access.isAdmin(user)) {
            throw new NotFoundException("News is not published: " + id);
        }
        model.addAttribute("news", news);
        model.addAttribute("people", byName(news.getPeople()));
        model.addAttribute("studios", byName(news.getStudios()));
        model.addAttribute("imageSource", imageService.getSource(news));
        return "news-article";
    }

    private List<? extends NamedEntity> byName(Collection<? extends NamedEntity> entities) {
        return entities.stream().filter(entity -> !entity.isHidden())
                .sorted(Comparator.comparing(NamedEntity::getName)).toList();
    }
}
