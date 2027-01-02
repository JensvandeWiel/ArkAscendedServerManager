CREATE TABLE players
(
    eos_id    VARCHAR(64) PRIMARY KEY,
    name      VARCHAR(255) NOT NULL,
    player_id BIGINT,
    banned    BOOLEAN      NOT NULL DEFAULT FALSE,
    last_seen BIGINT       NOT NULL DEFAULT 0
);
