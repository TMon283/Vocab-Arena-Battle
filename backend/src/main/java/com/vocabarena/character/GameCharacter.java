package com.vocabarena.character;

import java.util.List;

/** A playable character (Character GDD v1.0 §3). Cosmetic only: no gameplay stats exist on purpose. */
public record GameCharacter(String code, String displayName, String title, String element, String archetype,
                            String shortBio, String portraitAssetKey, String selectAssetKey,
                            String animationManifestKey, String vfxManifestKey, String sfxManifestKey,
                            List<Skill> skills) {

    public record Skill(String code, String displayName, String type, String trigger, String animationKey,
                        String vfxKey, String sfxKey, int durationMs) {
    }

    public Skill skill(String type) {
        return skills.stream().filter(s -> s.type().equals(type)).findFirst().orElseThrow();
    }
}
