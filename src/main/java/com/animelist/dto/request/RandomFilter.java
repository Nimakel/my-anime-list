package com.animelist.dto.request;

import com.animelist.model.Genre;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * Which titles a random one is chosen from. Without a choice it is the whole catalogue.
 */
@Data
public class RandomFilter {
    /** The title has all of them. */
    private List<Genre> genre = new ArrayList<>();
    private Integer from;
    private Integer to;
}
