CREATE TABLE message_status (
    id BIGSERIAL PRIMARY KEY,
    message_id BIGINT NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT message_status_unique UNIQUE (message_id, user_id),
    CONSTRAINT message_status_status_check CHECK (status IN ('SENT', 'DELIVERED', 'READ'))
);

CREATE INDEX idx_message_status_user_id ON message_status(user_id);
