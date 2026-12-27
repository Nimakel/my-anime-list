package com.animelist.controller;

import com.animelist.model.SiteSettings;
import com.animelist.repository.SiteSettingsRepository;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
public class SiteSettingsController {
    private final SiteSettingsRepository settingsRepository;

    /** The switch stands on every person's page, so it returns to the page it was used on. */
    @PostMapping("/admin/settings/people-news")
    public String setPeopleNewsVisible(@RequestParam boolean visible, @RequestParam Long person) {
        SiteSettings settings = settingsRepository.findById(SiteSettings.ID).orElseThrow();
        settings.setPeopleNewsVisible(visible);
        settingsRepository.save(settings);
        return "redirect:/people/" + person + "#news";
    }
}
