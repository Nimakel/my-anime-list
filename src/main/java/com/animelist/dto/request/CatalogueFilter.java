package com.animelist.dto.request;

import com.animelist.model.Anime;
import lombok.Data;

@Data
public class CatalogueFilter {
    private String q;
    private Anime.Kind kind;
    private Long studio;
    private Sorting sort = Sorting.NEW;

    /** Whether the whole catalogue is shown in the usual order. */
    public boolean isEmpty() {
        return (q == null || q.isBlank()) && kind == null && studio == null
                && sort != Sorting.TITLE;
    }

    public enum Sorting {
        NEW, TITLE
    }
}
