package com.vocabarena.identity;

import java.util.UUID;

/** A player account (ADR-002). Exactly one of loginName/googleSub is set. */
public record Account(UUID id, String loginName, String passwordHash, String googleSub, String nickname,
                      String avatarKey) {

    public boolean needsProfile() {
        return nickname == null || avatarKey == null;
    }

    public String provider() {
        return googleSub != null ? "GOOGLE" : "LOCAL";
    }
}
