package com.vocabarena.identity;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Validation for account data (ADR-002). Collects only what the game needs: no email, no real name. */
public final class AccountRules {

    private static final Pattern LOGIN_NAME = Pattern.compile("[a-z0-9_]{3,20}");
    // Letters of any script (Vietnamese included), digits and _, single spaces between words.
    private static final Pattern NICKNAME = Pattern.compile("[\\p{L}\\p{M}\\p{N}_]+( [\\p{L}\\p{M}\\p{N}_]+)*");
    // shortcut: tiny impersonation list; the content team must supply the real profanity list (Character GDD §12) before beta.
    private static final List<String> BLOCKED = List.of("admin", "moderator", "vocabarena", "support");
    private static final Set<String> AVATARS = Set.of(
            "avatar-1", "avatar-2", "avatar-3", "avatar-4", "avatar-5", "avatar-6", "avatar-7", "avatar-8");

    private AccountRules() {
    }

    /** Trimmed, lower-cased login name, or an error. Login names are never shown to other players. */
    public static String loginName(String raw) {
        String name = raw == null ? "" : raw.strip().toLowerCase(Locale.ROOT);
        if (!LOGIN_NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("login name must be 3-20 characters: a-z, 0-9 or _");
        }
        return name;
    }

    /** At least 8 characters and at most 72 UTF-8 bytes (bcrypt ignores anything longer). */
    public static boolean passwordOk(String raw) {
        return raw != null && raw.length() >= 8 && raw.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    public static String nickname(String raw) {
        String nick = raw == null ? "" : raw.strip();
        int length = nick.codePointCount(0, nick.length());
        if (length < 2 || length > 16 || !NICKNAME.matcher(nick).matches()) {
            throw new IllegalArgumentException("nickname must be 2-16 letters, digits, _ or single spaces");
        }
        String squashed = nick.toLowerCase(Locale.ROOT).replace(" ", "").replace("_", "");
        if (BLOCKED.stream().anyMatch(squashed::contains)) {
            throw new IllegalArgumentException("nickname is not allowed");
        }
        return nick;
    }

    public static String avatar(String raw) {
        if (!AVATARS.contains(raw)) {
            throw new IllegalArgumentException("unknown avatar");
        }
        return raw;
    }
}
