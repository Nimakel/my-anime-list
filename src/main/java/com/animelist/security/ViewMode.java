package com.animelist.security;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Whose eyes an administrator looks at the site with.
 */
@Getter
@RequiredArgsConstructor
public enum ViewMode {
    USER("Вы смотрите на сайт как обычный пользователь, без прав администратора."),
    GUEST("Вы смотрите на сайт как гость без аккаунта. Пока сайт закрыт, гости видят только "
            + "страницу входа, а так он будет выглядеть после открытия для всех.");

    /** Name of the session and request attribute. Pages read it from the request. */
    public static final String ATTRIBUTE = "viewMode";
    /** The page that switches modes. It always sees the real rights. */
    public static final String PATH = "/view-as";
    public static final String GUEST_AUTHORITY = "GUEST";

    private final String explanation;
}
