package com.animelist.controller;

import com.animelist.dto.request.RandomFilter;
import com.animelist.model.Anime;
import com.animelist.model.Genre;
import com.animelist.service.AppearanceService;
import com.animelist.service.CatalogueService;
import com.animelist.service.NewsService;
import com.animelist.service.PersonalListService;
import java.security.Principal;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@RequiredArgsConstructor
@Controller
public class HomeController {
    private static final int AIRING_SIZE = 20;
    private static final int TOP_SIZE = 10;
    private static final int NEWS_SIZE = 3;
    private static final int WATCHING_SIZE = 3;

    private final AppearanceService appearanceService;
    private final CatalogueService catalogueService;
    private final PersonalListService listService;
    private final NewsService newsService;

    @GetMapping("/")
    public String home(Principal principal, Model model) {
        model.addAttribute("airing", catalogueService.findAiring(AIRING_SIZE));
        model.addAttribute("top", listService.getTop(TOP_SIZE));
        model.addAttribute("news", newsService.find(false, null, null, 1, NEWS_SIZE));
        if (appearanceService.get(principal.getName()).shelves()) {
            model.addAttribute("watching",
                    listService.getWatching(principal.getName(), WATCHING_SIZE));
        }
        model.addAttribute("genres", Genre.ALL);
        // After a search without results the choice is still here.
        if (!model.containsAttribute("random")) {
            model.addAttribute("random", new RandomFilter());
        }
        return "home";
    }

    @GetMapping("/random")
    public String random(@ModelAttribute("random") RandomFilter filter,
                         RedirectAttributes flash) {
        Optional<Anime> found = catalogueService.findRandom(filter);
        if (found.isEmpty()) {
            flash.addFlashAttribute("random", filter);
            flash.addFlashAttribute("randomProblem",
                    "Таких тайтлов в каталоге нет. Уберите часть жанров или измените годы.");
            return "redirect:/#random";
        }
        return "redirect:/anime/" + found.get().getId();
    }
}
