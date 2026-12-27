package com.animelist.controller;

import com.animelist.service.InvitationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import java.net.URI;
import java.security.Principal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
@RequestMapping("/admin/invitations")
public class InvitationController {
    private static final Set<String> LOCAL_HOSTS = Set.of("localhost", "127.0.0.1");

    private final InvitationService invitationService;

    @GetMapping
    public String list(Model model) {
        URI site = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUri();
        model.addAttribute("invitations", invitationService.getAll());
        model.addAttribute("registrationUrl", site + "/register?code=");
        model.addAttribute("local", LOCAL_HOSTS.contains(site.getHost()));
        model.addAttribute("dates",
                DateTimeFormatter.ofPattern("dd.MM.yyyy").withZone(ZoneId.systemDefault()));
        return "invitations";
    }

    @PostMapping
    public String create(Principal principal) {
        invitationService.create(principal.getName());
        return "redirect:/admin/invitations";
    }

    @PostMapping("/{id}/revoke")
    public String revoke(@PathVariable Long id) {
        invitationService.revoke(id);
        return "redirect:/admin/invitations";
    }
}
