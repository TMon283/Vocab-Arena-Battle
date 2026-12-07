-- M6 / Character GDD v1.0 §3, §4, §11: the original roster. Characters are cosmetic: no gameplay stats on purpose.
-- Asset keys follow the GDD §9.2 naming convention; the client maps them to files (M7), the server only sends keys.
CREATE TABLE characters (
    code                   VARCHAR(50)  PRIMARY KEY,
    display_name           VARCHAR(100) NOT NULL,
    title                  VARCHAR(100) NOT NULL,
    element                VARCHAR(20)  NOT NULL CHECK (element IN ('FIRE', 'ICE', 'WIND', 'LIGHT')),
    archetype              VARCHAR(30)  NOT NULL,
    short_bio              TEXT         NOT NULL,
    portrait_asset_key     VARCHAR(150) NOT NULL,
    select_asset_key       VARCHAR(150) NOT NULL,
    animation_manifest_key VARCHAR(150) NOT NULL,
    vfx_manifest_key       VARCHAR(150) NOT NULL,
    sfx_manifest_key       VARCHAR(150) NOT NULL,
    is_playable            BOOLEAN      NOT NULL DEFAULT TRUE,
    sort_order             INT          NOT NULL
);

CREATE TABLE character_skills (
    code           VARCHAR(80)  PRIMARY KEY,
    character_code VARCHAR(50)  NOT NULL REFERENCES characters (code),
    display_name   VARCHAR(100) NOT NULL,
    skill_type     VARCHAR(20)  NOT NULL CHECK (skill_type IN ('BASIC', 'ULTIMATE')),
    trigger_type   VARCHAR(40)  NOT NULL CHECK (trigger_type IN ('CORRECT_ANSWER', 'THREE_CORRECT_STREAK')),
    animation_key  VARCHAR(150) NOT NULL,
    vfx_key        VARCHAR(150) NOT NULL,
    sfx_key        VARCHAR(150) NOT NULL,
    duration_ms    INT          NOT NULL,
    UNIQUE (character_code, skill_type) -- exactly one Basic and one Ultimate each (GDD §3.3)
);

INSERT INTO characters VALUES
    ('akira', 'Akira', 'Flame Striker', 'FIRE', 'SWORDSMAN',
     'Kiếm sĩ lửa quyết đoán, ra đòn dứt khoát.',
     'akira_portrait', 'akira_select', 'akira_animation', 'akira_vfx', 'akira_sfx', TRUE, 1),
    ('yuna', 'Yuna', 'Frost Mage', 'ICE', 'MAGE',
     'Pháp sư băng chính xác và thanh thoát.',
     'yuna_portrait', 'yuna_select', 'yuna_animation', 'yuna_vfx', 'yuna_sfx', TRUE, 2),
    ('ren', 'Ren', 'Wind Phantom', 'WIND', 'SPEEDSTER',
     'Chiến binh gió nhanh nhẹn, lướt đi như cơn lốc.',
     'ren_portrait', 'ren_select', 'ren_animation', 'ren_vfx', 'ren_sfx', TRUE, 3),
    ('sora', 'Sora', 'Light Guardian', 'LIGHT', 'GUARDIAN',
     'Hộ vệ ánh sáng điềm tĩnh và cao quý.',
     'sora_portrait', 'sora_select', 'sora_animation', 'sora_vfx', 'sora_sfx', TRUE, 4);

INSERT INTO character_skills VALUES
    ('blazing_slash',    'akira', 'Blazing Slash',    'BASIC',    'CORRECT_ANSWER',       'akira_basic_attack', 'fire_slash',       'akira_attack',   800),
    ('phoenix_burst',    'akira', 'Phoenix Burst',    'ULTIMATE', 'THREE_CORRECT_STREAK', 'akira_ultimate',     'phoenix_burst',    'akira_ultimate', 1700),
    ('frost_needle',     'yuna',  'Frost Needle',     'BASIC',    'CORRECT_ANSWER',       'yuna_basic_attack',  'frost_needle',     'yuna_attack',    800),
    ('crystal_blizzard', 'yuna',  'Crystal Blizzard', 'ULTIMATE', 'THREE_CORRECT_STREAK', 'yuna_ultimate',      'crystal_blizzard', 'yuna_ultimate',  1700),
    ('gale_dash',        'ren',   'Gale Dash',        'BASIC',    'CORRECT_ANSWER',       'ren_basic_attack',   'gale_dash',        'ren_attack',     750),
    ('tempest_spiral',   'ren',   'Tempest Spiral',   'ULTIMATE', 'THREE_CORRECT_STREAK', 'ren_ultimate',       'tempest_spiral',   'ren_ultimate',   1700),
    ('lumen_shot',       'sora',  'Lumen Shot',       'BASIC',    'CORRECT_ANSWER',       'sora_basic_attack',  'lumen_shot',       'sora_attack',    800),
    ('stellar_nova',     'sora',  'Stellar Nova',     'ULTIMATE', 'THREE_CORRECT_STREAK', 'sora_ultimate',      'stellar_nova',     'sora_ultimate',  1700);

-- Character GDD §7.2, §11.4: the locked character is kept with the match. NULL for matches played before M6.
ALTER TABLE match_players ADD COLUMN character_code VARCHAR(50) REFERENCES characters (code);
