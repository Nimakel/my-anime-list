ALTER TABLE reviews ADD COLUMN spoiler BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX reviews_user_idx ON reviews (user_id, created_at);
