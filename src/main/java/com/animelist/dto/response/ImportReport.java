package com.animelist.dto.response;

import java.io.Serializable;
import java.util.List;

/**
 * What happened to every title of an imported list.
 *
 * @param total   how many titles the file has
 * @param added   how many new entries the personal list got
 * @param updated how many entries were already there and have changed
 * @param kept    titles that were already in the list and stay as they were
 * @param changed titles that were saved, but not exactly as in the file
 * @param missing titles the site does not have
 * @param broken  records that could not be read
 */
public record ImportReport(int total, int added, int updated, List<Line> kept,
                           List<Line> changed, List<Line> missing, List<Line> broken)
        implements Serializable {
    /**
     * @param animeId the title on this site, null when it is not here
     * @param malId   the title on MyAnimeList, null when the file does not tell
     */
    public record Line(String title, String note, Long animeId, Long malId)
            implements Serializable {
    }
}
