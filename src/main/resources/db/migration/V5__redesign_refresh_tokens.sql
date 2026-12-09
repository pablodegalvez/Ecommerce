DELETE FROM refresh_token;

ALTER TABLE refresh_token
DROP CONSTRAINT IF EXISTS fk_refresh_token_user;

ALTER TABLE refresh_token
DROP CONSTRAINT IF EXISTS refresh_token_token_key;

ALTER TABLE refresh_token
    RENAME COLUMN token TO token_hash;

ALTER TABLE refresh_token
ALTER COLUMN token_hash TYPE VARCHAR(64);

ALTER TABLE refresh_token
    ADD COLUMN token_family UUID NOT NULL,
    ADD COLUMN created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    ADD COLUMN revoked BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN replaced_by_token_hash VARCHAR(64);

ALTER TABLE refresh_token
    ADD CONSTRAINT fk_refresh_token_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    ADD CONSTRAINT uk_refresh_token_hash UNIQUE (token_hash);

CREATE INDEX idx_refresh_token_user_id ON refresh_token (user_id);
CREATE INDEX idx_refresh_token_family ON refresh_token (token_family);
CREATE INDEX idx_refresh_token_expiry_date ON refresh_token (expiry_date);