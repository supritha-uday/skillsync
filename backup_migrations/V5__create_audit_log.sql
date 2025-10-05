CREATE TABLE IF NOT EXISTS audit_log (
   id BIGSERIAL PRIMARY KEY,
   actor_id BIGINT,
   user_id BIGINT,
   action VARCHAR(255),
   details TEXT,
   performed_at TIMESTAMP WITH TIME ZONE DEFAULT now()
);
