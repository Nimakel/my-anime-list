package com.animelist.controller;

import com.animelist.dto.request.ReviewForm;
import com.animelist.exception.ReviewException;
import com.animelist.service.ReviewService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.security.Principal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
public class ReviewController {
    private final ReviewService reviewService;

    @PostMapping("/anime/{id}/review")
    public String save(@PathVariable Long id, @ModelAttribute ReviewForm form,
                       Principal principal, RedirectAttributes flash) {
        try {
            reviewService.save(principal.getName(), id, form);
        } catch (ReviewException e) {
            flash.addFlashAttribute("reviewError", e.getMessage());
            flash.addFlashAttribute("reviewDraft", form);
        }
        return backTo(id);
    }

    @PostMapping("/anime/{id}/review/delete")
    public String delete(@PathVariable Long id, Principal principal) {
        reviewService.deleteOwn(principal.getName(), id);
        return backTo(id);
    }

    @PostMapping("/admin/reviews/{id}/hidden")
    public String setHidden(@PathVariable Long id, @RequestParam boolean hidden) {
        return backTo(reviewService.setHidden(id, hidden).getAnime().getId());
    }

    private String backTo(Long animeId) {
        return "redirect:/anime/" + animeId + "#reviews";
    }
}
