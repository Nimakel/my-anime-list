package com.animelist.service;

import com.animelist.dto.response.Favorites;

public interface FavoriteService {
    /** Last added first. */
    Favorites getFavorites(String login);

    boolean isFavoriteTitle(String login, Long animeId);

    boolean isFavoritePerson(String login, Long personId);

    void setFavoriteTitle(String login, Long animeId, boolean favorite);

    void setFavoritePerson(String login, Long personId, boolean favorite);
}
