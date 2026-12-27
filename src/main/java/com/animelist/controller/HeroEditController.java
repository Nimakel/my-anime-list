package com.animelist.controller;

import com.animelist.dto.request.HeroForm;
import com.animelist.model.Hero;
import com.animelist.service.HeroService;
import com.animelist.service.ImageService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/heroes")
public class HeroEditController extends NameEditController<Hero, HeroForm> {
    public HeroEditController(HeroService heroService, ImageService imageService) {
        super(heroService, imageService, new Section("/admin/heroes", "/heroes/", "/heroes",
                "Новый персонаж", "Изменить страницу персонажа", "Имя", "Это другой персонаж", "heroes"));
    }

    @ModelAttribute("lifeStatuses")
    public Hero.LifeStatus[] lifeStatuses() {
        return Hero.LifeStatus.values();
    }
}
