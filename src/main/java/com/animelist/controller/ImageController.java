package com.animelist.controller;

import com.animelist.exception.ImageException;
import com.animelist.exception.NotFoundException;
import com.animelist.lib.Access;
import com.animelist.model.Image;
import com.animelist.service.ImageService;
import com.animelist.service.ImageService.Subject;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.io.IOException;
import java.time.Duration;
import java.util.Locale;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
public class ImageController {
    private final ImageService imageService;

    @GetMapping("/images/{id}")
    public ResponseEntity<byte[]> image(@PathVariable Long id, Authentication user) {
        if (!Access.isAdmin(user) && imageService.isOfHidden(id)) {
            throw new NotFoundException("The image belongs to a hidden record: " + id);
        }
        Image image = imageService.get(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.getContentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable())
                .body(image.getData());
    }

    @PostMapping("/admin/{subject:anime|people|heroes|studios|news}/{id}/image")
    public String save(@PathVariable String subject, @PathVariable Long id,
                       @RequestParam MultipartFile file,
                       @RequestParam(required = false) String source,
                       RedirectAttributes flash) throws IOException {
        try {
            imageService.save(subject(subject), id, file.getBytes(), source);
            flash.addFlashAttribute("imageMessage", "Изображение сохранено.");
        } catch (ImageException e) {
            flash.addFlashAttribute("imageError", e.getMessage());
        }
        return "redirect:/admin/" + subject + "/" + id + "#image";
    }

    @PostMapping("/admin/{subject:anime|people|heroes|studios|news}/{id}/image/delete")
    public String delete(@PathVariable String subject, @PathVariable Long id,
                         RedirectAttributes flash) {
        imageService.delete(subject(subject), id);
        flash.addFlashAttribute("imageMessage", "Изображение удалено.");
        return "redirect:/admin/" + subject + "/" + id + "#image";
    }

    private Subject subject(String path) {
        return Subject.valueOf(path.toUpperCase(Locale.ROOT));
    }
}
