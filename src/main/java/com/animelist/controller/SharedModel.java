package com.animelist.controller;

import com.animelist.service.CommentService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Values the comments.html and reviews.html fragments need on every page that shows them.
 */
@ControllerAdvice(assignableTypes = {CatalogueController.class, PeopleController.class,
        HeroController.class, PersonalListController.class, ModerationController.class,
        NewsController.class, HomeController.class})
public class SharedModel {
    @ModelAttribute("dates")
    public DateTimeFormatter dates() {
        return DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm").withZone(ZoneId.systemDefault());
    }

    @ModelAttribute("maxCommentLength")
    public int maxCommentLength() {
        return CommentService.MAX_LENGTH;
    }
}
