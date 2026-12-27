package com.animelist.controller;

import com.animelist.dto.request.ListFilter;
import com.animelist.dto.response.Profile;
import com.animelist.exception.ListRuleException;
import com.animelist.lib.Access;
import com.animelist.model.Order;
import com.animelist.service.FavoriteService;
import com.animelist.service.PersonalListService;
import com.animelist.service.ReviewService;
import com.animelist.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;
import java.security.Principal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
public class PersonalListController {
    private final PersonalListService listService;
    private final FavoriteService favoriteService;
    private final ReviewService reviewService;
    private final UserService userService;

    /** The owner can open the page with ?guest=true to see what others see. */
    @GetMapping("/users/{login}")
    public String profile(@PathVariable String login, @ModelAttribute("filter") ListFilter filter,
                          @RequestParam(defaultValue = "false") boolean guest,
                          Authentication principal, Model model) {
        boolean owner = login.equalsIgnoreCase(principal.getName());
        Profile profile = listService.getProfile(login, filter, owner && !guest);
        model.addAttribute("profile", profile);
        model.addAttribute("account", userService.findByLogin(login).orElseThrow());
        model.addAttribute("favorites", favoriteService.getFavorites(profile.login()));
        model.addAttribute("reviews", reviewService.findAllByLogin(profile.login(),
                !guest && (owner || Access.isAdmin(principal))));
        model.addAttribute("owner", owner);
        model.addAttribute("editable", owner && !guest);
        model.addAttribute("statuses", Order.ListStatus.values());
        model.addAttribute("sortings", ListFilter.Sorting.values());
        model.addAttribute("maxNoteLength", PersonalListService.MAX_NOTE_LENGTH);
        model.addAttribute("back", UriComponentsBuilder.fromPath("/users/" + login)
                .queryParam("status", filter.getStatus() == null ? "" : filter.getStatus())
                .queryParam("sort", filter.getSort() == null ? "" : filter.getSort())
                .queryParam("q", "{q}").encode()
                .buildAndExpand(filter.getQ() == null ? "" : filter.getQ()).toUriString());
        return "profile";
    }

    @PostMapping("/anime/{id}/list/status")
    public String setStatus(@PathVariable Long id, @RequestParam Order.ListStatus status,
                            @RequestParam(required = false) String back, Principal principal,
                            RedirectAttributes flash) {
        return change(id, back, flash, "Статус: «" + status.getLabel() + "».",
                () -> listService.setStatus(principal.getName(), id, status));
    }

    @PostMapping("/anime/{id}/list/episodes")
    public String setEpisodes(@PathVariable Long id, @RequestParam int episodes,
                              @RequestParam(required = false) String back, Principal principal,
                              RedirectAttributes flash) {
        return change(id, back, flash, "Просмотрено серий: " + episodes + ".",
                () -> listService.setEpisodes(principal.getName(), id, episodes));
    }

    @PostMapping("/anime/{id}/list/note")
    public String setNote(@PathVariable Long id, @RequestParam String note,
                          @RequestParam(defaultValue = "false") boolean visible,
                          @RequestParam(required = false) String back, Principal principal,
                          RedirectAttributes flash) {
        return change(id, back, flash, "Заметка сохранена.",
                () -> listService.setNote(principal.getName(), id, note, visible));
    }

    @PostMapping("/anime/{id}/list/remove")
    public String remove(@PathVariable Long id, @RequestParam(required = false) String back,
                         Principal principal, RedirectAttributes flash) {
        return change(id, back, flash, "Тайтл убран из списка.",
                () -> listService.remove(principal.getName(), id));
    }

    @PostMapping("/anime/{id}/rating")
    public String rate(@PathVariable Long id, @RequestParam(required = false) Integer score,
                       @RequestParam(required = false) String back, Principal principal,
                       RedirectAttributes flash) {
        return change(id, back, flash, score == null ? "Оценка снята." : "Ваша оценка: " + score + ".",
                () -> listService.rate(principal.getName(), id, score));
    }

    private String change(Long animeId, String back, RedirectAttributes flash, String done,
                          Runnable change) {
        flash.addFlashAttribute("changedId", animeId);
        try {
            change.run();
            flash.addFlashAttribute("message", done);
        } catch (ListRuleException e) {
            flash.addFlashAttribute("problem", e.getMessage());
        }
        // Only a path on this site, never an address from outside.
        return back != null && back.startsWith("/users/")
                ? "redirect:" + back.replaceAll("[{}#\\r\\n]", "") + "#anime-" + animeId
                : "redirect:/anime/" + animeId + "#my";
    }
}
