package com.animelist.dto.response;

/**
 * @param average null when there are no votes
 */
public record RatingSummary(Double average, long votes) {
}
