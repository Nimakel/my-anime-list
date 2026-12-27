package com.animelist.controller;

import com.animelist.model.Comment;
import com.animelist.service.CommentService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.security.Principal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
public class CommentController {
    private final CommentService commentService;

    @PostMapping("/comments/{id}/delete")
    public String delete(@PathVariable Long id, Principal principal) {
        return backTo(commentService.deleteOwn(id, principal.getName()));
    }

    @PostMapping("/admin/comments/{id}/hidden")
    public String setHidden(@PathVariable Long id, @RequestParam boolean hidden) {
        return backTo(commentService.setHidden(id, hidden));
    }

    private String backTo(Comment comment) {
        return "redirect:/people/" + comment.getPerson().getId() + "#comments";
    }
}
