package com.animelist.dto.response;

import com.animelist.model.Review;

/**
 * @param score the rating the reviewer gave the title, if any
 */
public record ReviewView(Review review, Integer score) {
}
