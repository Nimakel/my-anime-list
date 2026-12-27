package com.animelist.dto.response;

import com.animelist.model.Anime;

/**
 * @param rating the average pulled towards the average of the whole site, the more the fewer votes
 */
public record TopEntry(Anime anime, Double average, long votes, Double rating) {
}
