package com.animelist.dto.response;

import com.animelist.model.Anime;
import com.animelist.model.Order;
import java.time.Instant;

/**
 * A row of a personal list as one particular viewer may see it. A private note is null for
 * everyone except its owner.
 */
public record ListEntry(Anime anime, Order.ListStatus status, int episodesWatched, Integer score,
                        String note, boolean notePublic, Instant changedAt) {
    public int episodesLeft() {
        return Math.max(0, anime.getReleasedEpisodes() - episodesWatched);
    }
}
