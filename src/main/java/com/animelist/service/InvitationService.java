package com.animelist.service;

import com.animelist.dto.request.UserRequestDto;
import com.animelist.model.Invitation;
import com.animelist.model.User;
import java.util.List;

public interface InvitationService {
    Invitation create(String creatorLogin);

    /** Returns an unused administrator invitation, creating one if there is none. */
    Invitation getForFirstAdmin();

    List<Invitation> getAll();

    boolean isUsable(String code);

    User register(String code, UserRequestDto request);

    void revoke(Long id);
}
