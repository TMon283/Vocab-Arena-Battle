package com.vocabarena.character.jdbc;

import com.vocabarena.character.GameCharacter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CharacterRepository {

    private final JdbcClient jdbc;

    public CharacterRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Playable characters in display order, each with its Basic and Ultimate skill. */
    public List<GameCharacter> findPlayable() {
        Map<String, List<GameCharacter.Skill>> skills = jdbc.sql("SELECT * FROM character_skills ORDER BY skill_type")
                .query((rs, n) -> Map.entry(rs.getString("character_code"), new GameCharacter.Skill(
                        rs.getString("code"), rs.getString("display_name"), rs.getString("skill_type"),
                        rs.getString("trigger_type"), rs.getString("animation_key"), rs.getString("vfx_key"),
                        rs.getString("sfx_key"), rs.getInt("duration_ms"))))
                .list().stream()
                .collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toList())));
        return jdbc.sql("SELECT * FROM characters WHERE is_playable ORDER BY sort_order")
                .query((rs, n) -> new GameCharacter(rs.getString("code"), rs.getString("display_name"),
                        rs.getString("title"), rs.getString("element"), rs.getString("archetype"),
                        rs.getString("short_bio"), rs.getString("portrait_asset_key"),
                        rs.getString("select_asset_key"), rs.getString("animation_manifest_key"),
                        rs.getString("vfx_manifest_key"), rs.getString("sfx_manifest_key"),
                        skills.getOrDefault(rs.getString("code"), List.of())))
                .list();
    }
}
