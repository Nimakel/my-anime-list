package com.animelist.service.impl;

import com.animelist.model.Role;
import com.animelist.model.User;
import com.animelist.repository.UserRepository;
import com.animelist.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;
import lombok.AllArgsConstructor;
import com.animelist.dto.response.UserCard;
import com.animelist.exception.AccountException;
import com.animelist.exception.NotFoundException;
import com.animelist.service.RoleService;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;

@AllArgsConstructor
@Service
@Transactional
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RoleService roleService;
    private final SessionRegistry sessionRegistry;

    @Override
    public User add(User user) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return userRepository.save(user);
    }

    @Override
    public User get(Long id) {
        return userRepository.findById(id).orElseThrow(() ->
                new RuntimeException("Can't get User from DB by ID: " + id));
    }

    @Override
    public Optional<User> findByLogin(String login) {
        return userRepository.findByLoginIgnoreCase(login);
    }

    @Override
    public User update(Long id, User user) {
        User reference = userRepository.findById(id).orElseThrow(() ->
                new RuntimeException("Can't get User from DB for update by ID: " + id));
        reference.setLogin(user.getLogin());
        reference.setRoles(user.getRoles());
        return reference;
    }

    @Override
    public List<User> findByRole(Role role) {
        return userRepository.findAllByRole(role);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserCard> getCards() {
        Map<Long, Long> titles = userRepository.countTitles().stream().collect(Collectors.toMap(
                UserRepository.TitleCount::userId, UserRepository.TitleCount::titles));
        return userRepository.findAll().stream()
                .map(user -> new UserCard(user, titles.getOrDefault(user.getId(), 0L)))
                .sorted(Comparator.comparing(card -> card.user().getLogin(),
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Override
    public User setAdmin(Long id, boolean admin) {
        User user = userRepository.findById(id).orElseThrow(() ->
                new NotFoundException("No user with ID: " + id));
        if (user.isOwner()) {
            throw new AccountException("Права главного администратора нельзя изменить.");
        }
        user.getRoles().clear();
        user.getRoles().add(roleService.getByName(
                admin ? Role.RoleName.ADMIN : Role.RoleName.USER));
        // Rights are kept in the session, so the old ones would work until it ends.
        signOut(user.getLogin(), null);
        return user;
    }

    @Override
    public void changePassword(String login, String oldPassword, String newPassword,
                               String sessionId) {
        User user = findByLogin(login).orElseThrow();
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new AccountException("Старый пароль введён неверно.");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        signOut(login, sessionId);
    }

    private void signOut(String login, String exceptSessionId) {
        sessionRegistry.getAllPrincipals().stream()
                .filter(principal -> principal instanceof UserDetails details
                        && details.getUsername().equals(login))
                .flatMap(principal -> sessionRegistry.getAllSessions(principal, false).stream())
                .filter(session -> !session.getSessionId().equals(exceptSessionId))
                .forEach(SessionInformation::expireNow);
    }
}
