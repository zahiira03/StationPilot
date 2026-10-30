ALTER TABLE app_users ADD COLUMN failed_login_attempts INTEGER NOT NULL DEFAULT 0 CHECK (failed_login_attempts >= 0);
CREATE TABLE refresh_sessions (
 id BIGSERIAL PRIMARY KEY, token_hash VARCHAR(64) NOT NULL UNIQUE,
 user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
 token_version BIGINT NOT NULL, expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
 consumed BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX idx_refresh_sessions_user ON refresh_sessions(user_id);
CREATE TABLE administrative_audits (
 id BIGSERIAL PRIMARY KEY, actor_user_id BIGINT, station_id BIGINT,
 action VARCHAR(80) NOT NULL, entity_type VARCHAR(80) NOT NULL,
 entity_id BIGINT, created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL
);
