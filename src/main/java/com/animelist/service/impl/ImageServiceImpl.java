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
        if (file.length > 0) {
            save(subject, id, read(file, source));
            return;
        }
        String cleanSource = cleanSource(source);
        Illustrated owner = owner(subject, id);
        if (owner.getImageId() == null) {
            throw new ImageException("Выберите файл.");
        }
        get(owner.getImageId()).setSource(cleanSource);
    }

    @Override
    public void save(Subject subject, Long id, Picture picture) {
        Image image = new Image();
        image.setContentType(picture.contentType());
        image.setData(picture.data());
        image.setSource(picture.source());
        replace(owner(subject, id), imageRepository.save(image).getId());
    }

    @Override
    public Picture read(byte[] file, String source) {
        String cleanSource = cleanSource(source);
        if (file.length > MAX_BYTES) {
            throw new ImageException("Файл слишком большой, можно до 10 МБ.");
        }
        PictureReader.Picture picture = PictureReader.read(file);
        return new Picture(picture.contentType(), picture.data(), cleanSource);
    }

    @Override
    public String cleanSource(String source) {
        String result = source == null || source.isBlank() ? null : source.strip();
        if (result != null && result.length() > MAX_SOURCE_LENGTH) {
            throw new ImageException("Источник: не больше " + MAX_SOURCE_LENGTH + " символов.");
        }
        return result;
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
