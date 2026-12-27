package com.animelist.controller;

import com.animelist.dto.request.ModerationFilter;
import com.animelist.repository.CommentRepository;
import com.animelist.service.CommentService;
import com.animelist.service.ReviewService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import lombok.RequiredArgsConstructor;

/**
 * Every review and comment of the site in one list.
 */
@RequiredArgsConstructor
@Controller
@RequestMapping("/admin/moderation")
public class ModerationController {
    private static final int PAGE_SIZE = 30;
    private final CommentRepository commentRepository;
    private final CommentService commentService;
    private final ReviewService reviewService;

    @GetMapping
    public String list(@ModelAttribute("filter") ModerationFilter filter,
                       @RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("kinds", ModerationFilter.Kind.values());
        model.addAttribute("result", commentRepository.findPosts(
                filter.getKind() == null ? "" : filter.getKind().name(), filter.isHidden(),
                filter.getQ() == null ? "" : filter.getQ().strip(),
                PageRequest.of(Math.max(page, 1) - 1, PAGE_SIZE)));
        return "moderation";
    }

    @PostMapping("/{type}/{id}/hidden")
    public String setHidden(@PathVariable ModerationFilter.Kind type, @PathVariable Long id,
                            @RequestParam("value") boolean hidden,
                            @ModelAttribute ModerationFilter filter,
                            @RequestParam(defaultValue = "1") int page, RedirectAttributes back) {
        switch (type) {
            case REVIEW -> reviewService.setHidden(id, hidden);
            case COMMENT -> commentService.setHidden(id, hidden);
        }
        return backTo(filter, page, back);
    }

    @PostMapping("/{type}/{id}/delete")
    public String delete(@PathVariable ModerationFilter.Kind type, @PathVariable Long id,
                         @ModelAttribute ModerationFilter filter,
                         @RequestParam(defaultValue = "1") int page, RedirectAttributes back) {
        switch (type) {
            case REVIEW -> reviewService.delete(id);
            case COMMENT -> commentService.delete(id);
        }
        return backTo(filter, page, back);
    }

    private String backTo(ModerationFilter filter, int page, RedirectAttributes back) {
        back.addAttribute("kind", filter.getKind());
        back.addAttribute("hidden", filter.isHidden());
        back.addAttribute("q", filter.getQ());
        back.addAttribute("page", page);
        return "redirect:/admin/moderation";
    }
}
