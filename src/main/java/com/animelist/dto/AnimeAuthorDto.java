package com.animelist.dto;

import com.animelist.model.AnimeAuthor;

public record AnimeAuthorDto(Long authorId, AnimeAuthor.Job job) {
}
