-- The manager's admin, join, whitelist and ban lists. An empty cluster_id is the global list.
CREATE TABLE access_entries
(
    kind       VARCHAR(32)  NOT NULL,
    eos_id     VARCHAR(64)  NOT NULL,
    cluster_id VARCHAR(64)  NOT NULL DEFAULT '',
    name       VARCHAR(255) NOT NULL,
    excluded   BOOLEAN      NOT NULL DEFAULT FALSE,
    updated_at BIGINT       NOT NULL DEFAULT 0,
    PRIMARY KEY (kind, eos_id, cluster_id)
);

INSERT INTO access_entries (kind, eos_id, name)
SELECT 'BAN', eos_id, name
FROM players
WHERE banned;

-- The number on the implant differs from server to server.
CREATE TABLE player_implants
(
    eos_id    VARCHAR(64) NOT NULL,
    server_id VARCHAR(64) NOT NULL,
    player_id BIGINT      NOT NULL,
    PRIMARY KEY (eos_id, server_id)
);
