package com.animelist.dto.request;

import com.animelist.model.Anime;
import com.animelist.model.Genre;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class CatalogueFilter {
    private String q;
    private Anime.Kind kind;
    private Long studio;
    /** The title has all of them. */
    private List<Genre> genre = new ArrayList<>();
    private Sorting sort = Sorting.NEW;

    public enum Sorting {
        NEW, TITLE
    }
}
