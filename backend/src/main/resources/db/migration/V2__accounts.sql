-- ADR-002: two kinds of account, no email, no real name, no Google profile data.
CREATE TABLE accounts (
    id            UUID         PRIMARY KEY,
    login_name    VARCHAR(20)  UNIQUE,          -- registered accounts only, stored lower-case
    password_hash VARCHAR(100),                 -- registered accounts only (bcrypt, {bcrypt} prefix)
    google_sub    VARCHAR(255) UNIQUE,          -- Google accounts only: the stable OpenID subject id
    nickname      VARCHAR(64),                  -- shown to other players; NULL until a Google player picks one
    avatar_key    VARCHAR(20),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT one_sign_in_method CHECK (
        (login_name IS NOT NULL AND password_hash IS NOT NULL AND google_sub IS NULL)
        OR (google_sub IS NOT NULL AND login_name IS NULL AND password_hash IS NULL))
);
