package com.animelist.dto.response;

import com.animelist.model.Order;
import com.animelist.model.Rating;
import java.util.List;
import java.util.Map;

/**
 * A user's public page: the list after filtering, and totals over the whole list.
 *
 * @param otherRatings ratings of titles that are not in the list
 */
public record Profile(String login, List<ListEntry> entries, Map<Order.ListStatus, Long> counts,
                      long total, long episodesWatched, Double averageScore,
                      List<Rating> otherRatings) {
    /** Whether the title is among the entries left after filtering. */
    public boolean contains(Long animeId) {
        return entries.stream().anyMatch(entry -> entry.anime().getId().equals(animeId));
    }
}
