package com.animelist.security;

import org.springframework.stereotype.Component;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Counts attempts to sign in, so that nobody can guess a password by trying many of them.
 * The limit belongs to one login from one address: mistakes of other people don't lock its owner out.
 */
@Component
public class LoginAttempts {
    public static final int LIMIT = 10;
    static final Duration PAUSE = Duration.ofMinutes(15);
    static final int MAX_KEYS = 10_000;
    private static final int MAX_LOGIN_LENGTH = 100;
    private final Clock clock;
    /** The oldest come first. */
    private final Map<Key, Series> attempts = new LinkedHashMap<>();

    public LoginAttempts() {
        this(Clock.systemUTC());
    }

    LoginAttempts(Clock clock) {
        this.clock = clock;
    }

    /** Counts one more attempt. Returns false if it must not be made. */
    public synchronized boolean start(String login, String address) {
        Instant now = clock.instant();
        forgetOld(now);
        Key key = Key.of(login, address);
        Series series = attempts.get(key);
        if (series == null) {
            attempts.put(key, new Series(1, now));
            return true;
        }
        if (series.count() >= LIMIT) {
            return false;
        }
        attempts.put(key, new Series(series.count() + 1, series.start()));
        return true;
    }

    public synchronized void succeed(String login, String address) {
        attempts.remove(Key.of(login, address));
    }

    private void forgetOld(Instant now) {
        Iterator<Series> oldest = attempts.values().iterator();
        while (oldest.hasNext()) {
            boolean expired = !oldest.next().start().plus(PAUSE).isAfter(now);
            if (!expired && attempts.size() < MAX_KEYS) {
                return;
            }
            oldest.remove();
        }
    }

    private record Series(int count, Instant start) {
    }

    private record Key(String login, String address) {
        private static Key of(String login, String address) {
            String name = login == null ? "" : login.strip().toLowerCase(Locale.ROOT);
            return new Key(name.substring(0, Math.min(name.length(), MAX_LOGIN_LENGTH)), address);
        }
    }
}
