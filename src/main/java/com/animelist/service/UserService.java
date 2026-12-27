package com.animelist.service;

import com.animelist.model.Role;
import com.animelist.model.User;
import java.util.List;
import java.util.Optional;
import com.animelist.dto.response.UserCard;

public interface UserService {
    User add(User user);

    User get(Long id);

    Optional<User> findByLogin(String login);

    User update(Long id, User user);

    List<User> findByRole(Role role);

    /** Everyone in alphabetical order. */
    List<UserCard> getCards();

    /** Gives or takes the rights of an administrator. The user has to sign in again. */
    User setAdmin(Long id, boolean admin);

    /** Signs the user out everywhere except the given session. */
    void changePassword(String login, String oldPassword, String newPassword, String sessionId);
}
