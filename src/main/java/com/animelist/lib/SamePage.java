package com.animelist.lib;

import java.net.URI;

/**
 * Where to return after a button that is on every page.
 */
public final class SamePage {
    private SamePage() {
    }

    /**
     * Only the path is taken, so the address can't lead to another site.
     *
     * @param referer the page with the button, null when the browser hides it
     */
    public static String from(String referer) {
        try {
            URI uri = URI.create(referer == null ? "/" : referer);
            String path = uri.getRawPath();
            if (path == null || !path.matches("/[^/\\\\].*") || path.equals("/login")) {
                return "/";
            }
            return path + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery());
        } catch (IllegalArgumentException e) {
            return "/";
        }
    }
}
