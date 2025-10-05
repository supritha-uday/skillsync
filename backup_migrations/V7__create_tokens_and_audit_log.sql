-- V7__create_tokens_and_audit_log.sql
-- Combined migration: creates audit_log and tokens tables if they don't exist.
-- V4__create_audit_log.sql
CREATE TABLE IF NOT EXISTS refresh_tokens (
   id BIGSERIAL PRIMARY KEY,
   user_id BIGINT NOT NULL,
   token TEXT NOT NULL,
   revoked BOOLEAN DEFAULT FALSE,
   created_at TIMESTAMP WITH TIME ZONE DEFAULT now()
);

-- Ensure audit_log exists (safe even if V5 created it)
CREATE TABLE IF NOT EXISTS audit_log (
  id BIGSERIAL PRIMARY KEY,
  action VARCHAR(255) NOT NULL,
  actor_id BIGINT,
  details TEXT,
  ip VARCHAR(100),
  performed_at TIMESTAMP WITH TIME ZONE DEFAULT now(),
  user_id BIGINT
);
