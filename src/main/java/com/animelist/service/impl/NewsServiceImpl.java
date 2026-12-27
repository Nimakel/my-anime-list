package com.animelist.service.impl;

import com.animelist.dto.request.NewsForm;
import com.animelist.exception.NotFoundException;
import com.animelist.model.NamedEntity;
import com.animelist.model.News;
import com.animelist.repository.AuthorRepository;
import com.animelist.repository.ImageRepository;
import com.animelist.repository.NewsRepository;
import com.animelist.repository.StudioRepository;
import com.animelist.service.NewsService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
@Transactional
public class NewsServiceImpl implements NewsService {
    private final NewsRepository newsRepository;
    private final AuthorRepository authorRepository;
    private final StudioRepository studioRepository;
    private final ImageRepository imageRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<News> find(boolean withDrafts, Long person, Long studio, int page, int size) {
        return newsRepository.find(withDrafts, person, studio,
                PageRequest.of(Math.max(page, 1) - 1, size));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasStudioNews(Long studioId) {
        return newsRepository.existsByStudiosIdAndPublishedAtIsNotNull(studioId);
    }

    @Override
    @Transactional(readOnly = true)
    public News get(Long id) {
        return newsRepository.findById(id).orElseThrow(() ->
                new NotFoundException("No news with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public NewsForm getForm(Long id) {
        News news = get(id);
        NewsForm form = new NewsForm();
        form.setTitle(news.getTitle());
        form.setText(news.getText());
        form.setPublished(news.getPublishedAt() != null);
        form.setPeople(ids(news.getPeople()));
        form.setStudios(ids(news.getStudios()));
        return form;
    }

    @Override
    public News save(Long id, NewsForm form) {
        News news = id == null ? new News() : get(id);
        news.setTitle(form.getTitle().strip());
        news.setText(form.getText().strip());
        if (!form.isPublished()) {
            news.setPublishedAt(null);
        } else if (news.getPublishedAt() == null) {
            // Editing a published article doesn't move it to the top.
            news.setPublishedAt(Instant.now());
        }
        news.setPeople(new HashSet<>(authorRepository.findAllById(form.getPeople())));
        news.setStudios(new HashSet<>(studioRepository.findAllById(form.getStudios())));
        return newsRepository.save(news);
    }

    @Override
    public void delete(Long id) {
        News news = get(id);
        newsRepository.delete(news);
        if (news.getImageId() != null) {
            newsRepository.flush();
            imageRepository.deleteById(news.getImageId());
        }
    }

    private List<Long> ids(Collection<? extends NamedEntity> entities) {
        return entities.stream().sorted(Comparator.comparing(NamedEntity::getName))
                .map(NamedEntity::getId).toList();
    }
}
