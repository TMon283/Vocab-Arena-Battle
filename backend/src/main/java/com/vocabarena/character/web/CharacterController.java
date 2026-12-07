package com.vocabarena.character.web;

import com.vocabarena.character.GameCharacter;
import com.vocabarena.character.jdbc.CharacterRepository;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Character catalog for the select screen (Character GDD v1.0 §7.3). Contract: docs/api/BATTLE_API.md. */
@RestController
public class CharacterController {

    private final CharacterRepository characters;

    public CharacterController(CharacterRepository characters) {
        this.characters = characters;
    }

    @GetMapping("/api/v1/characters")
    List<GameCharacter> characters() {
        return characters.findPlayable();
    }
}
