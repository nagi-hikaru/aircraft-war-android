CREATE TABLE IF NOT EXISTS leaderboard_entries (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    difficulty ENUM('easy', 'medium', 'hell') NOT NULL,
    name VARCHAR(24) NOT NULL,
    score BIGINT NOT NULL CHECK (score >= 0),
    achieved_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY unique_difficulty_name (difficulty, name),
    KEY leaderboard_order (difficulty, score DESC, achieved_at, id)
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin;
