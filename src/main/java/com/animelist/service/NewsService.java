package com.animelist.service;

import com.animelist.dto.request.NewsForm;
import com.animelist.model.News;
import org.springframework.data.domain.Page;

public interface NewsService {
    /** Page numbers start with 1. Null for a person or a studio means any. */
    Page<News> find(boolean withDrafts, Long person, Long studio, int page, int size);

    boolean hasStudioNews(Long studioId);

    News get(Long id);

    NewsForm getForm(Long id);

    /** Creates an article when id is null. */
    News save(Long id, NewsForm form);

    void delete(Long id);
}
