-- One row per player and track. Experience is the only number stored; a level is always derived from it
-- through the curve in the track file, so lowering a maximum level lowers what a stored total buys and
-- nothing has to be migrated.
--
-- experience  the running total since the last prestige
-- prestige    how many times this player has reset this track
CREATE TABLE IF NOT EXISTS {prefix}progress (
    player_id  VARCHAR(36) NOT NULL,
    track_id   VARCHAR(32) NOT NULL,
    experience BIGINT      NOT NULL DEFAULT 0,
    prestige   INTEGER     NOT NULL DEFAULT 0,
    PRIMARY KEY (player_id, track_id)
);

-- The leaderboard sorts by experience inside one track, and the refresh runs that query once a minute.
-- No IF NOT EXISTS on the index: MySQL rejects it, and the runner applies each migration exactly once.
-- against every row the plugin has ever written.
CREATE INDEX {prefix}progress_rank ON {prefix}progress (track_id, experience DESC);

-- One row per reward a player has taken. A prestige deletes the rows of that track, so the rewards can be
-- earned again on the next climb.
CREATE TABLE IF NOT EXISTS {prefix}claim (
    player_id VARCHAR(36) NOT NULL,
    track_id  VARCHAR(32) NOT NULL,
    reward_id VARCHAR(48) NOT NULL,
    PRIMARY KEY (player_id, track_id, reward_id)
);

-- The temporary multiplier. One row per player, because a second boost replaces the first rather than
-- stacking with it.
CREATE TABLE IF NOT EXISTS {prefix}boost (
    player_id     VARCHAR(36) NOT NULL,
    multiplier    DOUBLE PRECISION NOT NULL,
    expires_at_ms BIGINT      NOT NULL,
    PRIMARY KEY (player_id)
);

-- The name a player last logged in under. The leaderboard shows names, and the server cannot resolve one
-- for an offline player without a call to Mojang.
CREATE TABLE IF NOT EXISTS {prefix}name (
    player_id VARCHAR(36) NOT NULL,
    name      VARCHAR(16) NOT NULL,
    PRIMARY KEY (player_id)
);
