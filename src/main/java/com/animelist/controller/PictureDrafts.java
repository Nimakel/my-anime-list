package com.animelist.controller;

import com.animelist.dto.request.RecordExtras;
import com.animelist.exception.ImageException;
import com.animelist.service.ImageService;
import com.animelist.service.ImageService.Picture;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Base64;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;
import org.springframework.validation.Errors;

/**
 * The picture of a record that is not saved yet. A browser can't fill in a file field again,
 * so when the form comes back with a mistake the picture waits in the session.
 */
@Component
@RequiredArgsConstructor
public class PictureDrafts {
    private static final String KEY = "pictureDraft-";

    private final ImageService imageService;

    /** Null when no picture is chosen. Problems with the file go to errors. */
    Picture read(RecordExtras extras, Errors errors, HttpSession session) {
        boolean sent = extras.getFile() != null && !extras.getFile().isEmpty();
        Picture earlier = extras.getDraft() == null ? null
                : (Picture) session.getAttribute(KEY + extras.getDraft());
        try {
            if (sent) {
                return imageService.read(extras.getFile().getBytes(), extras.getSource());
            }
            if (earlier != null) {
                return earlier.withSource(imageService.cleanSource(extras.getSource()));
            }
            if (extras.getSource() != null && !extras.getSource().isBlank()) {
                errors.reject("picture", "Указан источник, но не выбран файл изображения.");
            }
        } catch (ImageException e) {
            errors.reject("picture", e.getMessage());
            return sent ? null : earlier;
        } catch (IOException e) {
            errors.reject("picture", "Файл не загрузился. Выберите его ещё раз.");
        }
        return null;
    }

    /** Keeps the picture until the form is sent again. */
    void keep(Picture picture, RecordExtras extras, HttpSession session, Model model) {
        forget(extras, session);
        extras.setDraft(null);
        if (picture != null) {
            extras.setDraft(UUID.randomUUID().toString());
            session.setAttribute(KEY + extras.getDraft(), picture);
            model.addAttribute("draftPicture", "data:" + picture.contentType() + ";base64,"
                    + Base64.getEncoder().encodeToString(picture.data()));
        }
    }

    void forget(RecordExtras extras, HttpSession session) {
        if (extras.getDraft() != null) {
            session.removeAttribute(KEY + extras.getDraft());
        }
    }
}
