package com.animelist.dto.response;

import com.animelist.model.User;

/** A user in the list of users. */
public record UserCard(User user, long titles) {
}
