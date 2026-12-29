ALTER TABLE users
    ADD handle VARCHAR(30) UNIQUE,
    ADD bio VARCHAR(400),
    ADD avatar MEDIUMBLOB,
    ADD session_version INT NOT NULL DEFAULT 0;

CREATE TABLE refresh_tokens (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    token_hash VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL UNIQUE,
    expires_at DATETIME(6) NOT NULL,
    revoked_at DATETIME(6),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- A coluna token de V1 passa a receber exclusivamente SHA-256 hexadecimal.
UPDATE verification_tokens SET used_at = UTC_TIMESTAMP(), token = SHA2(token, 256);
