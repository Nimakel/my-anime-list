package com.animelist.controller;

import com.animelist.dto.response.Appearance;
import com.animelist.exception.NotFoundException;
import com.animelist.lib.PaletteTheme;
import com.animelist.lib.Palettes;
import com.animelist.lib.SamePage;
import com.animelist.model.Look;
import com.animelist.service.AppearanceService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.Duration;
import java.util.List;
import lombok.RequiredArgsConstructor;

/**
 * The page works by itself, and appearance.js also shows it as a panel over any other page.
 */
@RequiredArgsConstructor
@Controller
public class AppearanceController {
    private static final List<Integer> SIZES = List.of(2, 3, 4);

    private final AppearanceService appearanceService;

    /**
     * @param size how many colours the listed palettes have, by default as many as the chosen one
     */
    @GetMapping("/appearance")
    public String page(@RequestParam(required = false) Integer size, Principal principal,
                       Model model) {
        Appearance current = appearanceService.get(principal.getName());
        int shown = size != null && SIZES.contains(size) ? size
                : current.palette().colours().size();
        model.addAttribute("looks", Look.values());
        model.addAttribute("sizes", SIZES);
        model.addAttribute("size", shown);
        model.addAttribute("palettes", Palettes.ALL.stream()
                .filter(palette -> palette.colours().size() == shown).toList());
        return "appearance";
    }

    /**
     * @param back returns to the page with the button instead of the appearance page
     */
    @PostMapping("/appearance")
    public String change(@RequestParam(required = false) Look look,
                         @RequestParam(required = false) Integer palette,
                         @RequestParam(required = false) Boolean dark,
                         @RequestParam(defaultValue = "false") boolean reset,
                         @RequestParam(required = false) Integer size,
                         @RequestParam(defaultValue = "false") boolean back,
                         @RequestHeader(value = HttpHeaders.REFERER, required = false)
                         String page, Principal principal) {
        if (reset) {
            appearanceService.resetColours(principal.getName());
            return "redirect:/appearance";
        }
        appearanceService.change(principal.getName(), look, palette, dark);
        if (back) {
            return "redirect:" + SamePage.from(page);
        }
        return size != null && SIZES.contains(size) ? "redirect:/appearance?size=" + size
                : "redirect:/appearance";
    }

    @GetMapping("/css/palette/{number}-{mode:light|dark}.css")
    public ResponseEntity<String> colours(@PathVariable int number, @PathVariable String mode) {
        if (!Palettes.exists(number)) {
            throw new NotFoundException("No palette with number: " + number);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofHours(1)))
                .contentType(new MediaType("text", "css", StandardCharsets.UTF_8))
                .body(PaletteTheme.css(Palettes.get(number), mode.equals("dark")));
    }
}
