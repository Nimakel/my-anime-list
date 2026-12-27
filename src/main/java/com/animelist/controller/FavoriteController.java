package com.animelist.controller;

import com.animelist.service.FavoriteService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.security.Principal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
public class FavoriteController {
    private final FavoriteService favoriteService;

    @PostMapping("/anime/{id}/favorite")
    public String title(@PathVariable Long id, @RequestParam boolean favorite,
                        Principal principal) {
        favoriteService.setFavoriteTitle(principal.getName(), id, favorite);
        return "redirect:/anime/" + id;
    }

    @PostMapping("/people/{id}/favorite")
    public String person(@PathVariable Long id, @RequestParam boolean favorite,
                         Principal principal) {
        favoriteService.setFavoritePerson(principal.getName(), id, favorite);
        return "redirect:/people/" + id;
    }

    @PostMapping("/heroes/{id}/favorite")
    public String hero(@PathVariable Long id, @RequestParam boolean favorite,
                       Principal principal) {
        favoriteService.setFavoriteHero(principal.getName(), id, favorite);
        return "redirect:/heroes/" + id;
    }
}
