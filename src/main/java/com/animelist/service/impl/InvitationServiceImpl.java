package com.animelist.service.impl;

import com.animelist.dto.request.UserRequestDto;
import com.animelist.exception.InvalidInvitationException;
import com.animelist.exception.LoginTakenException;
import com.animelist.model.Invitation;
import com.animelist.model.Role;
import com.animelist.model.User;
import com.animelist.repository.InvitationRepository;
import com.animelist.service.InvitationService;
import com.animelist.service.RoleService;
import com.animelist.service.UserService;
import com.animelist.service.mapper.impl.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Service
@Transactional
public class InvitationServiceImpl implements InvitationService {
    private static final Duration LIFETIME = Duration.ofDays(7);
    private static final int CODE_BYTES = 24;

    private final InvitationRepository invitationRepository;
    private final UserService userService;
    private final RoleService roleService;
    private final UserMapper userMapper;
    private final SecureRandom random = new SecureRandom();

    @Override
    public Invitation create(String creatorLogin) {
        return create(Role.RoleName.USER, userService.findByLogin(creatorLogin).orElseThrow());
    }

    @Override
    public Invitation getForFirstAdmin() {
        return invitationRepository.findFirstByRoleAndUsedByIsNullAndExpiresAtAfter(
                        Role.RoleName.ADMIN, Instant.now())
                .orElseGet(() -> create(Role.RoleName.ADMIN, null));
    }

    @Override
    public List<Invitation> getAll() {
        return invitationRepository.findAllByOrderByCreatedAtDesc();
    }

    @Override
    public boolean isUsable(String code) {
        return invitationRepository.findUsable(code, Instant.now()).isPresent();
    }

    @Override
    public User register(String code, UserRequestDto request) {
        Invitation invitation = invitationRepository.findUsableForUpdate(code, Instant.now())
                .orElseThrow(InvalidInvitationException::new);
        if (userService.findByLogin(request.getLogin()).isPresent()) {
            throw new LoginTakenException();
        }
        User user = userMapper.mapToModel(request);
        user.setRoles(new HashSet<>(Set.of(roleService.getByName(invitation.getRole()))));
        Role owner = roleService.getByName(Role.RoleName.OWNER);
        if (invitation.getRole() == Role.RoleName.ADMIN
                && userService.findByRole(owner).isEmpty()) {
            user.getRoles().add(owner);
        }
        userService.add(user);
        invitation.setUsedBy(user);
        invitation.setUsedAt(Instant.now());
        return user;
    }

    @Override
    public void revoke(Long id) {
        invitationRepository.deleteUnused(id);
    }

    private Invitation create(Role.RoleName role, User creator) {
        byte[] code = new byte[CODE_BYTES];
        random.nextBytes(code);
        Invitation invitation = new Invitation();
        invitation.setCode(Base64.getUrlEncoder().withoutPadding().encodeToString(code));
        invitation.setRole(role);
        invitation.setCreatedBy(creator);
        invitation.setExpiresAt(Instant.now().plus(LIFETIME));
        return invitationRepository.save(invitation);
    }
}
