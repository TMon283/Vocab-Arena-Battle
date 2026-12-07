-- M5 / ADR-004 §9 / SAD §8: finished 1v1 matches, written once in one transaction when the result is known.
CREATE TABLE matches (
    id          UUID        PRIMARY KEY,
    topic       VARCHAR(50) NOT NULL,
    cefr_level  VARCHAR(2)  NOT NULL,
    direction   VARCHAR(10) NOT NULL,
    started_at  TIMESTAMPTZ NOT NULL,
    finished_at TIMESTAMPTZ NOT NULL,
    outcome     VARCHAR(4)  NOT NULL CHECK (outcome IN ('WIN', 'DRAW')),
    winner_id   UUID        REFERENCES accounts (id),
    CHECK ((outcome = 'WIN') = (winner_id IS NOT NULL))
);

CREATE TABLE match_players (
    match_id           UUID   NOT NULL REFERENCES matches (id),
    account_id         UUID   NOT NULL REFERENCES accounts (id),
    correct_count      INT    NOT NULL,
    wrong_count        INT    NOT NULL,
    timeout_count      INT    NOT NULL,
    longest_streak     INT    NOT NULL,
    completion_time_ms BIGINT NOT NULL,
    PRIMARY KEY (match_id, account_id)
);

CREATE INDEX idx_match_players_account ON match_players (account_id);

-- FR-VOC-007: the question as it was played; later content edits do not change history.
CREATE TABLE match_questions (
    match_id           UUID        NOT NULL REFERENCES matches (id),
    question_number    INT         NOT NULL,
    vocabulary_item_id VARCHAR(80) NOT NULL, -- no FK: content may be retired, the snapshot stays
    prompt             TEXT        NOT NULL,
    correct_text       TEXT        NOT NULL,
    PRIMARY KEY (match_id, question_number)
);

-- One scored answer per player and question (SAD risk T1: no double scoring).
CREATE TABLE match_answers (
    match_id        UUID       NOT NULL,
    account_id      UUID       NOT NULL,
    question_number INT        NOT NULL,
    outcome         VARCHAR(7) NOT NULL CHECK (outcome IN ('CORRECT', 'WRONG', 'TIMEOUT')),
    selected_text   TEXT,      -- NULL on timeout
    answer_time_ms  BIGINT     NOT NULL,
    PRIMARY KEY (match_id, account_id, question_number),
    FOREIGN KEY (match_id, account_id) REFERENCES match_players (match_id, account_id),
    FOREIGN KEY (match_id, question_number) REFERENCES match_questions (match_id, question_number)
);
