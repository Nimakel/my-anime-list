package com.animelist.service.impl;

import com.animelist.exception.ImageException;
import com.animelist.exception.NotFoundException;
import com.animelist.lib.PictureReader;
import com.animelist.model.Illustrated;
import com.animelist.model.Image;
import com.animelist.repository.ImageRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.AuthorService;
import com.animelist.service.HeroService;
import com.animelist.service.ImageService;
import com.animelist.service.NewsService;
import com.animelist.service.StudioService;
import com.animelist.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
@Transactional
public class ImageServiceImpl implements ImageService {
    private final ImageRepository imageRepository;
    private final AnimeService animeService;
    private final AuthorService authorService;
    private final HeroService heroService;
    private final StudioService studioService;
    private final NewsService newsService;
    private final UserService userService;

    @Override
    @Transactional(readOnly = true)
    public Image get(Long id) {
        return imageRepository.findById(id).orElseThrow(() ->
                new NotFoundException("No image with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isOfHidden(Long id) {
        return imageRepository.isOfHidden(id);
    }

    @Override
    @Transactional(readOnly = true)
    public String getSource(Illustrated owner) {
        return owner.getImageId() == null ? null
                : imageRepository.findSource(owner.getImageId()).orElse(null);
    }

    @Override
    public void save(Subject subject, Long id, byte[] file, String source) {
        Illustrated owner = owner(subject, id);
        String cleanSource = source == null || source.isBlank() ? null : source.strip();
        if (cleanSource != null && cleanSource.length() > MAX_SOURCE_LENGTH) {
            throw new ImageException("Источник: не больше " + MAX_SOURCE_LENGTH + " символов.");
        }
        if (file.length == 0) {
            if (owner.getImageId() == null) {
                throw new ImageException("Выберите файл.");
            }
            get(owner.getImageId()).setSource(cleanSource);
            return;
        }
        if (file.length > MAX_BYTES) {
            throw new ImageException("Файл слишком большой, можно до 10 МБ.");
        }
        PictureReader.Picture picture = PictureReader.read(file);
        Image image = new Image();
        image.setContentType(picture.contentType());
        image.setData(picture.data());
        image.setSource(cleanSource);
        replace(owner, imageRepository.save(image).getId());
    }

    @Override
    public void delete(Subject subject, Long id) {
        replace(owner(subject, id), null);
    }

    private void replace(Illustrated owner, Long imageId) {
        Long previous = owner.getImageId();
        owner.setImageId(imageId);
        if (previous != null) {
            imageRepository.deleteById(previous);
        }
    }

    private Illustrated owner(Subject subject, Long id) {
        return switch (subject) {
            case ANIME -> animeService.get(id);
            case PEOPLE -> authorService.get(id);
            case HEROES -> heroService.get(id);
            case STUDIOS -> studioService.get(id);
            case NEWS -> newsService.get(id);
            case USERS -> userService.get(id);
        };
    }
}
