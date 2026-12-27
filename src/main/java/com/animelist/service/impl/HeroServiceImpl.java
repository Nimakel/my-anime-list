package com.animelist.service.impl;

import com.animelist.dto.request.HeroForm;
import com.animelist.model.AnimeHero;
import com.animelist.model.Hero;
import com.animelist.repository.CommentRepository;
import com.animelist.repository.FavoriteRepository;
import com.animelist.repository.HeroRepository;
import com.animelist.repository.ImageRepository;
import com.animelist.service.HeroService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class HeroServiceImpl extends NamedEntityServiceImpl<Hero, HeroForm>
        implements HeroService {
    private final HeroRepository heroRepository;
    private final CommentRepository commentRepository;
    private final FavoriteRepository favoriteRepository;

    public HeroServiceImpl(HeroRepository repository, ImageRepository imageRepository,
                           CommentRepository commentRepository,
                           FavoriteRepository favoriteRepository) {
        super(repository, imageRepository, Hero::new, HeroForm::new);
        this.heroRepository = repository;
        this.commentRepository = commentRepository;
        this.favoriteRepository = favoriteRepository;
    }

    @Override
    public Map<Long, String> getTitles() {
        return heroRepository.findTitles().stream().collect(Collectors.toMap(
                HeroRepository.HeroTitle::heroId, HeroRepository.HeroTitle::title));
    }

    @Override
    public Map<Long, AnimeHero.HeroRole> getRoles(Long animeId) {
        return heroRepository.findRoles(animeId).stream().collect(Collectors.toMap(
                HeroRepository.RoleInTitle::heroId, HeroRepository.RoleInTitle::role));
    }

    @Override
    protected void showDetails(Hero hero, HeroForm form) {
        form.setDescription(hero.getDescription());
        form.setLifeStatus(hero.getLifeStatus());
    }

    @Override
    protected void saveDetails(HeroForm form, Hero hero) {
        String description = form.getDescription();
        hero.setDescription(description == null || description.isBlank()
                ? null : description.strip());
        hero.setLifeStatus(form.getLifeStatus());
    }

    @Override
    protected void mergeDetails(Hero duplicate, Hero main) {
        if (main.getDescription() == null) {
            main.setDescription(duplicate.getDescription());
        }
        if (main.getLifeStatus() == null) {
            main.setLifeStatus(duplicate.getLifeStatus());
        }
        commentRepository.moveHeroComments(duplicate.getId(), main.getId());
        favoriteRepository.copyHeroFavorites(duplicate.getId(), main.getId());
    }
}
