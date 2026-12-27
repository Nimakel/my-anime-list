package com.animelist.service;

import com.animelist.dto.request.ListFilter;
import com.animelist.dto.response.ListEntry;
import com.animelist.dto.response.Profile;
import com.animelist.dto.response.RatingSummary;
import com.animelist.dto.response.TopEntry;
import com.animelist.model.Order;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Personal lists and ratings. Changes that break a rule throw
 * {@link com.animelist.exception.ListRuleException}.
 */
public interface PersonalListService {
    int TOP_SIZE = 100;
    /** How many votes a title needs for its own average to weigh half of its place in the top. */
    int TOP_EXTRA_VOTES = 5;
    int MAX_NOTE_LENGTH = 2000;

    /** Private notes are included only when withPrivateNotes is true. */
    Profile getProfile(String login, ListFilter filter, boolean withPrivateNotes);

    /** The user's own entry, with the note. */
    Optional<ListEntry> findEntry(String login, Long animeId);

    Optional<Integer> findScore(String login, Long animeId);

    RatingSummary getRatingSummary(Long animeId);

    /** Average scores by title id, without titles nobody has rated. */
    Map<Long, Double> getAverages(Collection<Long> animeIds);

    /** What the user is watching now, recently changed first. Empty for guests. */
    List<ListEntry> getWatching(String login, int limit);

    /** The best rated titles, taking the number of votes into account. */
    List<TopEntry> getTop();

    /** Only the first places. */
    List<TopEntry> getTop(int size);

    /** Starts with 1. Empty when the title is not in the top. */
    Optional<Integer> findTopPlace(Long animeId);

    /** Adds the title to the list when it isn't there. Completed marks all episodes. */
    void setStatus(String login, Long animeId, Order.ListStatus status);

    /** Watching the first or the last episode also changes the status. */
    void setEpisodes(String login, Long animeId, int episodes);

    void setNote(String login, Long animeId, String note, boolean visibleToGuests);

    void remove(String login, Long animeId);

    /** Null removes the rating. The title doesn't have to be in the list. */
    void rate(String login, Long animeId, Integer score);
}
