package com.animelist.controller;

import com.animelist.dto.request.NameForm;
import com.animelist.lib.ListPage;
import com.animelist.model.Studio;
import com.animelist.service.ImageService;
import com.animelist.service.StudioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/studios")
public class StudioEditController extends NameEditController<Studio, NameForm> {
    private final StudioService studioService;

    public StudioEditController(StudioService studioService, ImageService imageService,
                                PictureDrafts drafts) {
        super(studioService, imageService, drafts, new Section("/admin/studios", "/catalogue?studio=",
                "Новая студия", "Изменить студию", "Название", "Это другая студия", "studios"));
        this.studioService = studioService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("q", q);
        model.addAttribute("titleCounts", studioService.countTitles());
        model.addAttribute("result", ListPage.of(studioService.search(q).stream()
                .filter(studio -> !studio.isHidden()).toList(), page));
        return "studios";
    }
}
