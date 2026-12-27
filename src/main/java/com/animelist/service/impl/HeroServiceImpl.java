package com.animelist.service.impl;

import com.animelist.dto.request.HeroForm;
import com.animelist.model.Anime;
import com.animelist.model.AnimeHero;
import com.animelist.model.Hero;
import com.animelist.repository.CommentRepository;
import com.animelist.repository.FavoriteRepository;
import com.animelist.repository.HeroRepository;
import com.animelist.repository.ImageRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.HeroService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class HeroServiceImpl extends NamedEntityServiceImpl<Hero, HeroForm>
        implements HeroService {
    private final HeroRepository heroRepository;
    private final CommentRepository commentRepository;
    private final FavoriteRepository favoriteRepository;
    private final AnimeService animeService;

    public HeroServiceImpl(HeroRepository repository, ImageRepository imageRepository,
                           CommentRepository commentRepository,
                           FavoriteRepository favoriteRepository,
                           AnimeService animeService) {
        super(repository, imageRepository, Hero::new, HeroForm::new);
        this.heroRepository = repository;
        this.commentRepository = commentRepository;
        this.favoriteRepository = favoriteRepository;
        this.animeService = animeService;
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
        animeService.findAllByHeroId(hero.getId()).stream()
                .sorted(Comparator.comparing(Anime::getTitle))
                .forEach(anime -> anime.getHeroes().stream()
                        .filter(link -> link.getHero().getId().equals(hero.getId()))
                        .forEach(link -> form.getWorks().computeIfAbsent(link.getRole(),
                                role -> new ArrayList<>()).add(anime.getId())));
    }

    @Override
    protected void saveWorks(HeroForm form, Hero hero) {
        animeService.setWorks(hero, form.getWorks());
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
