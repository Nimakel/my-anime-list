package com.animelist.service.impl;

import com.animelist.dto.response.Favorites;
import com.animelist.exception.NotFoundException;
import com.animelist.model.Favorite;
import com.animelist.model.User;
import com.animelist.repository.FavoriteRepository;
import com.animelist.repository.UserRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.AuthorService;
import com.animelist.service.FavoriteService;
import com.animelist.service.HeroService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
@Transactional
public class FavoriteServiceImpl implements FavoriteService {
    private final FavoriteRepository favoriteRepository;
    private final UserRepository userRepository;
    private final AnimeService animeService;
    private final AuthorService authorService;
    private final HeroService heroService;

    @Override
    @Transactional(readOnly = true)
    public Favorites getFavorites(String login) {
        List<Favorite> all = favoriteRepository.findAllByUserLoginOrderByCreatedAtDescIdDesc(login);
        return new Favorites(
                all.stream().map(Favorite::getAnime)
                        .filter(item -> item != null && !item.isHidden()).toList(),
                all.stream().map(Favorite::getPerson)
                        .filter(item -> item != null && !item.isHidden()).toList(),
                all.stream().map(Favorite::getHero)
                        .filter(item -> item != null && !item.isHidden()).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isFavoriteTitle(String login, Long animeId) {
        return favoriteRepository.findByUserLoginAndAnimeId(login, animeId).isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isFavoritePerson(String login, Long personId) {
        return favoriteRepository.findByUserLoginAndPersonId(login, personId).isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isFavoriteHero(String login, Long heroId) {
        return favoriteRepository.findByUserLoginAndHeroId(login, heroId).isPresent();
    }

    @Override
    public void setFavoriteTitle(String login, Long animeId, boolean favorite) {
        User user = lock(login);
        change(user, favoriteRepository.findByUserLoginAndAnimeId(login, animeId), favorite,
                created -> created.setAnime(animeService.get(animeId)));
    }

    @Override
    public void setFavoritePerson(String login, Long personId, boolean favorite) {
        User user = lock(login);
        change(user, favoriteRepository.findByUserLoginAndPersonId(login, personId), favorite,
                created -> created.setPerson(authorService.get(personId)));
    }

    @Override
    public void setFavoriteHero(String login, Long heroId, boolean favorite) {
        User user = lock(login);
        change(user, favoriteRepository.findByUserLoginAndHeroId(login, heroId), favorite,
                created -> created.setHero(heroService.get(heroId)));
    }

    private void change(User user, Optional<Favorite> existing, boolean favorite,
                        Consumer<Favorite> subject) {
        if (!favorite) {
            existing.ifPresent(favoriteRepository::delete);
        } else if (existing.isEmpty()) {
            Favorite created = new Favorite();
            created.setUser(user);
            subject.accept(created);
            favoriteRepository.save(created);
        }
    }

    /** Two quick clicks must not add the same thing twice. */
    private User lock(String login) {
        return userRepository.findByLoginForUpdate(login).orElseThrow(() ->
                new NotFoundException("No user with login: " + login));
    }
}
