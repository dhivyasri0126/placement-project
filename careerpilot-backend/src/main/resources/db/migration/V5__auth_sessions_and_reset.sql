-- CareerPilot Flyway Migration V5: Refresh Sessions and Password Reset Tokens

-- 1. Refresh Sessions Table (opaque/hashed refresh tokens with rotation & reuse detection)
CREATE TABLE refresh_sessions (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    issued_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    rotated_from_id BIGINT REFERENCES refresh_sessions(id) ON DELETE SET NULL,
    last_used_at TIMESTAMPTZ,
    device_metadata VARCHAR(255)
);

CREATE INDEX idx_refresh_sessions_user ON refresh_sessions(user_id, revoked_at);
CREATE INDEX idx_refresh_sessions_expires ON refresh_sessions(expires_at);

-- 2. Password Reset Tokens Table (single-use hashed recovery tokens)
CREATE TABLE password_reset_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_password_reset_user ON password_reset_tokens(user_id, expires_at);
