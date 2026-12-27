package com.animelist.service;

import com.animelist.dto.response.Appearance;
import com.animelist.model.Look;

public interface AppearanceService {
    /** People without an account see the default look. */
    Appearance get(String login);

    /** Null leaves a value as it was. */
    void change(String login, Look look, Integer palette, Boolean dark);

    /** Brings back the look's own colours. */
    void resetColours(String login);
}
