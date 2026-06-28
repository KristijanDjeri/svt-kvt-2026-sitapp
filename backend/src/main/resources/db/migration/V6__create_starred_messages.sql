CREATE TABLE starred_messages (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    message_id BIGINT NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
    starred_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT starred_messages_unique UNIQUE (user_id, message_id)
);

CREATE INDEX idx_starred_messages_user_id ON starred_messages(user_id);
