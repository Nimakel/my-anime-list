package com.animelist.dto.response;

import com.animelist.model.Anime;
import com.animelist.model.Author;
import java.util.List;

public record Favorites(List<Anime> titles, List<Author> people) {
    public boolean isEmpty() {
        return titles.isEmpty() && people.isEmpty();
    }
}
