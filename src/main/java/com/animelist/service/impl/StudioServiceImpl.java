package com.animelist.service.impl;

import com.animelist.dto.request.NameForm;
import com.animelist.model.Studio;
import com.animelist.repository.ImageRepository;
import com.animelist.repository.NamedEntityRepository;
import com.animelist.repository.NewsRepository;
import com.animelist.repository.StudioRepository;
import com.animelist.service.StudioService;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class StudioServiceImpl extends NamedEntityServiceImpl<Studio, NameForm>
        implements StudioService {
    private final StudioRepository studioRepository;
    private final NewsRepository newsRepository;

    public StudioServiceImpl(StudioRepository repository, ImageRepository imageRepository,
                             NewsRepository newsRepository) {
        super(repository, imageRepository, Studio::new, NameForm::new);
        this.studioRepository = repository;
        this.newsRepository = newsRepository;
    }

    @Override
    public Map<Long, Long> countTitles() {
        return studioRepository.countTitles().stream().collect(Collectors.toMap(
                NamedEntityRepository.TitleCount::id, NamedEntityRepository.TitleCount::titles));
    }

    @Override
    protected void mergeDetails(Studio duplicate, Studio main) {
        newsRepository.copyStudioNews(duplicate.getId(), main.getId());
    }
}
