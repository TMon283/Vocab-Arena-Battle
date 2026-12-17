-- M6-003 / ADR-020: roster v2.0. Character codes stay, so characters locked in earlier matches stay valid.
ALTER TABLE characters DROP CONSTRAINT characters_element_check;

UPDATE characters SET title = 'Ice-Lightning Mage', element = 'ICE_LIGHTNING', archetype = 'MAGE',
    short_bio = 'Pháp sư băng–sét điềm tĩnh, ra đòn chính xác và nhanh.' WHERE code = 'akira';
UPDATE characters SET title = 'Flame Fighter', element = 'FIRE', archetype = 'FIGHTER',
    short_bio = 'Chiến binh lửa quyết đoán, ra đòn dứt khoát.' WHERE code = 'ren';
UPDATE characters SET title = 'Violet Butterfly Mage', element = 'VIOLET', archetype = 'MAGE',
    short_bio = 'Pháp sư bướm tím nhẹ nhàng và bí ẩn.' WHERE code = 'sora';

ALTER TABLE characters ADD CONSTRAINT characters_element_check
    CHECK (element IN ('ICE_LIGHTNING', 'ICE', 'FIRE', 'VIOLET'));

DELETE FROM character_skills WHERE code IN ('gale_dash', 'tempest_spiral', 'lumen_shot', 'stellar_nova');

-- Akira's fire skills move to Ren (Character GDD v2.0 §4.3); the VFX keys stay, the character keys follow Ren.
UPDATE character_skills SET character_code = 'ren',
    animation_key = replace(animation_key, 'akira_', 'ren_'), sfx_key = replace(sfx_key, 'akira_', 'ren_')
    WHERE code IN ('blazing_slash', 'phoenix_burst');

INSERT INTO character_skills VALUES
    ('thunder_shard',  'akira', 'Thunder Shard',  'BASIC',    'CORRECT_ANSWER',       'akira_basic_attack', 'thunder_shard',  'akira_attack',   800),
    ('glacial_storm',  'akira', 'Glacial Storm',  'ULTIMATE', 'THREE_CORRECT_STREAK', 'akira_ultimate',     'glacial_storm',  'akira_ultimate', 1700),
    ('violet_flutter', 'sora',  'Violet Flutter', 'BASIC',    'CORRECT_ANSWER',       'sora_basic_attack',  'violet_flutter', 'sora_attack',    800),
    ('amethyst_swarm', 'sora',  'Amethyst Swarm', 'ULTIMATE', 'THREE_CORRECT_STREAK', 'sora_ultimate',      'amethyst_swarm', 'sora_ultimate',  1700);
