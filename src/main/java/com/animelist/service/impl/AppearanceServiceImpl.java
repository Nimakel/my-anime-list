package com.animelist.service.impl;

import com.animelist.dto.response.Appearance;
import com.animelist.exception.NotFoundException;
import com.animelist.lib.Palettes;
import com.animelist.model.Look;
import com.animelist.model.User;
import com.animelist.repository.UserRepository;
import com.animelist.service.AppearanceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
@Transactional
public class AppearanceServiceImpl implements AppearanceService {
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public Appearance get(String login) {
        return userRepository.findByLoginIgnoreCase(login)
                .map(user -> appearance(user.getLook(), user.getPalette(), user.getDark()))
                .orElseGet(() -> appearance(Look.DEFAULT, null, null));
    }

    @Override
    public void change(String login, Look look, Integer palette, Boolean dark) {
        User user = getUser(login);
        if (look != null) {
            user.setLook(look);
        }
        if (palette != null) {
            if (!Palettes.exists(palette)) {
                throw new NotFoundException("No palette with number: " + palette);
            }
            user.setPalette(palette);
        }
        if (dark != null) {
            user.setDark(dark);
        }
    }

    @Override
    public void resetColours(String login) {
        User user = getUser(login);
        user.setPalette(null);
        user.setDark(null);
    }

    private User getUser(String login) {
        return userRepository.findByLoginIgnoreCase(login).orElseThrow(() ->
                new NotFoundException("No user with login: " + login));
    }

    private Appearance appearance(Look look, Integer palette, Boolean dark) {
        return new Appearance(look,
                Palettes.get(palette == null ? look.getPalette() : palette),
                dark == null ? look.isDark() : dark, palette != null || dark != null);
    }
}
