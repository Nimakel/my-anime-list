package com.animelist.service.impl;

import com.animelist.dto.request.NameForm;
import com.animelist.model.Studio;
import com.animelist.repository.ImageRepository;
import com.animelist.repository.StudioRepository;
import com.animelist.service.StudioService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class StudioServiceImpl extends NamedEntityServiceImpl<Studio, NameForm>
        implements StudioService {
    public StudioServiceImpl(StudioRepository repository, ImageRepository imageRepository) {
        super(repository, imageRepository, Studio::new, NameForm::new);
    }
}
