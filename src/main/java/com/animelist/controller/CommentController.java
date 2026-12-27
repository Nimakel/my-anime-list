package com.animelist.controller;

import com.animelist.model.Comment;
import com.animelist.service.CommentService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.security.Principal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
public class CommentController {
    private final CommentService commentService;

    @PostMapping("/people/{id}/comments")
    public String addToPerson(@PathVariable Long id, @RequestParam String text,
                              @RequestParam(defaultValue = "false") boolean spoiler,
                              Principal principal, RedirectAttributes flash) {
        if (isValid(text, spoiler, flash)) {
            commentService.addToPerson(id, principal.getName(), clean(text), spoiler);
        }
        return "redirect:/people/" + id + "#comments";
    }

    @PostMapping("/heroes/{id}/comments")
    public String addToHero(@PathVariable Long id, @RequestParam String text,
                            @RequestParam(defaultValue = "false") boolean spoiler,
                            Principal principal, RedirectAttributes flash) {
        if (isValid(text, spoiler, flash)) {
            commentService.addToHero(id, principal.getName(), clean(text), spoiler);
        }
        return "redirect:/heroes/" + id + "#comments";
    }

    @PostMapping("/anime/{id}/comments")
    public String addToTitle(@PathVariable Long id, @RequestParam String text,
                             @RequestParam(defaultValue = "false") boolean spoiler,
                             Principal principal, RedirectAttributes flash) {
        if (isValid(text, spoiler, flash)) {
            commentService.addToTitle(id, principal.getName(), clean(text), spoiler);
        }
        return "redirect:/anime/" + id + "#comments";
    }

    @PostMapping("/comments/{id}/delete")
    public String delete(@PathVariable Long id, Principal principal) {
        return backTo(commentService.deleteOwn(id, principal.getName()));
    }

    @PostMapping("/admin/comments/{id}/hidden")
    public String setHidden(@PathVariable Long id, @RequestParam boolean hidden) {
        return backTo(commentService.setHidden(id, hidden));
    }

    private String backTo(Comment comment) {
        String page = comment.getAnime() != null ? "/anime/" + comment.getAnime().getId()
                : comment.getHero() != null ? "/heroes/" + comment.getHero().getId()
                : "/people/" + comment.getPerson().getId();
        return "redirect:" + page + "#comments";
    }

    private boolean isValid(String text, boolean spoiler, RedirectAttributes flash) {
        String comment = clean(text);
        if (!comment.isEmpty() && comment.length() <= CommentService.MAX_LENGTH) {
            return true;
        }
        flash.addFlashAttribute("commentText", text);
        flash.addFlashAttribute("commentSpoiler", spoiler);
        flash.addFlashAttribute("commentError", comment.isEmpty() ? "Напишите комментарий."
                : "Комментарий: не больше " + CommentService.MAX_LENGTH + " символов.");
        return false;
    }

    /** Browsers send line breaks as two characters but count them as one. */
    private String clean(String text) {
        return text.replace("\r\n", "\n").strip();
    }
}
