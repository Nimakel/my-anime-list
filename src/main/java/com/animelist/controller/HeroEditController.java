package com.animelist.controller;

import com.animelist.dto.request.HeroForm;
import com.animelist.model.AnimeHero;
import com.animelist.model.Hero;
import com.animelist.service.AnimeService;
import com.animelist.service.HeroService;
import com.animelist.service.ImageService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import java.util.List;

@Controller
@RequestMapping("/admin/heroes")
public class HeroEditController extends NameEditController<Hero, HeroForm> {
    private final AnimeService animeService;

    public HeroEditController(HeroService heroService, ImageService imageService,
                              PictureDrafts drafts, AnimeService animeService) {
        super(heroService, imageService, drafts, new Section("/admin/heroes", "/heroes/",
                "Новый персонаж", "Изменить страницу персонажа", "Имя", "Это другой персонаж", "heroes"));
        this.animeService = animeService;
    }

    @ModelAttribute("lifeStatuses")
    public Hero.LifeStatus[] lifeStatuses() {
        return Hero.LifeStatus.values();
    }

    @Override
    protected void addWorks(HeroForm form, Model model) {
        model.addAttribute("workRoles", AnimeHero.HeroRole.values());
        model.addAttribute("workTitles", animeService.getNames(form.getWorks().values().stream()
                .flatMap(List::stream).distinct().toList()));
    }
}
