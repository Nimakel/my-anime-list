package com.animelist.dto.response;

import com.animelist.model.Anime;
import com.animelist.model.Author;
import com.animelist.model.Hero;
import java.util.List;

public record Favorites(List<Anime> titles, List<Author> people, List<Hero> heroes) {
    public boolean isEmpty() {
        return titles.isEmpty() && people.isEmpty() && heroes.isEmpty();
    }
}
