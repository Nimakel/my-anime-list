package com.animelist.controller;

import com.animelist.exception.AccountException;
import com.animelist.lib.ListPage;
import com.animelist.lib.SamePage;
import com.animelist.service.ImageService;
import com.animelist.service.ImageService.Subject;
import com.animelist.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@RequiredArgsConstructor
@Controller
public class UserController {
    private final UserService userService;
    private final ImageService imageService;

    @GetMapping("/users")
    public String list(@RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("result", ListPage.of(userService.getCards(), page));
        return "users";
    }

    /** Only for the owner, see SecurityConfig. */
    @PostMapping("/admin/users/{id}/admin")
    public String setAdmin(@PathVariable Long id, @RequestParam boolean value,
                           @RequestHeader(value = HttpHeaders.REFERER, required = false)
                           String page, RedirectAttributes flash) {
        try {
            String login = userService.setAdmin(id, value).getLogin();
            flash.addFlashAttribute("rightsMessage", value
                    ? login + " теперь администратор. Права появятся после нового входа."
                    : login + " больше не администратор.");
        } catch (AccountException e) {
            flash.addFlashAttribute("rightsError", e.getMessage());
        }
        return "redirect:" + SamePage.from(page);
    }

    @PostMapping("/admin/users/{id}/photo/delete")
    public String deletePhoto(@PathVariable Long id,
                              @RequestHeader(value = HttpHeaders.REFERER, required = false)
                              String page) {
        imageService.delete(Subject.USERS, id);
        return "redirect:" + SamePage.from(page);
    }
}
