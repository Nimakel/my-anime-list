package com.animelist.controller;

import com.animelist.dto.request.PasswordForm;
import com.animelist.exception.AccountException;
import com.animelist.exception.ImageException;
import com.animelist.exception.ListFileException;
import com.animelist.model.User;
import com.animelist.service.ImageService;
import com.animelist.service.ImageService.Subject;
import com.animelist.service.ListImportService;
import com.animelist.service.UserService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.io.IOException;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** What users change in their own accounts. */
@RequiredArgsConstructor
@Controller
@RequestMapping("/account")
public class AccountController {
    private static final String REPORT = "importReport";

    private final UserService userService;
    private final ImageService imageService;
    private final ListImportService importService;

    @GetMapping
    public String settings(Principal principal, Model model) {
        model.addAttribute("account", user(principal));
        return "account";
    }

    @PostMapping("/photo")
    public String savePhoto(@RequestParam MultipartFile file, Principal principal,
                            RedirectAttributes flash) throws IOException {
        try {
            imageService.save(Subject.USERS, user(principal).getId(), file.getBytes(), null);
            flash.addFlashAttribute("photoMessage", "Фото сохранено.");
        } catch (ImageException e) {
            flash.addFlashAttribute("photoError", e.getMessage());
        }
        return "redirect:/account";
    }

    @PostMapping("/photo/delete")
    public String deletePhoto(Principal principal, RedirectAttributes flash) {
        imageService.delete(Subject.USERS, user(principal).getId());
        flash.addFlashAttribute("photoMessage", "Фото удалено.");
        return "redirect:/account";
    }

    @PostMapping("/password")
    public String changePassword(@Valid PasswordForm form, BindingResult errors,
                                 Principal principal, HttpSession session,
                                 RedirectAttributes flash) {
        List<String> problems = errors.getAllErrors().stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage).toList();
        if (problems.isEmpty()) {
            try {
                userService.changePassword(principal.getName(), form.getOldPassword(),
                        form.getNewPassword(), session.getId());
                flash.addFlashAttribute("passwordMessage",
                        "Пароль изменён. На других устройствах нужно войти заново.");
            } catch (AccountException e) {
                problems = List.of(e.getMessage());
            }
        }
        flash.addFlashAttribute("passwordErrors", problems);
        return "redirect:/account#password";
    }

    /** The report stays until the next import or until the user signs out. */
    @GetMapping("/import")
    public String importForm(HttpSession session, Model model) {
        model.addAttribute("report", session.getAttribute(REPORT));
        return "import";
    }

    @PostMapping("/import")
    public String importList(@RequestParam MultipartFile file,
                             @RequestParam(defaultValue = "false") boolean update,
                             Principal principal, HttpSession session, RedirectAttributes flash)
            throws IOException {
        session.removeAttribute(REPORT);
        try {
            session.setAttribute(REPORT,
                    importService.importList(principal.getName(), file.getBytes(), update));
        } catch (ListFileException e) {
            flash.addFlashAttribute("fileError", e.getMessage());
        }
        return "redirect:/account/import";
    }

    private User user(Principal principal) {
        return userService.findByLogin(principal.getName()).orElseThrow();
    }
}
