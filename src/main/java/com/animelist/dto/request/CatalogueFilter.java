package com.animelist.dto.request;

import com.animelist.model.Anime;
import lombok.Data;

@Data
public class CatalogueFilter {
    private String q;
    private Anime.Kind kind;
    private Long studio;
    private Sorting sort = Sorting.NEW;

    public enum Sorting {
        NEW, TITLE
    }
}
