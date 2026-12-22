CREATE TABLE user_sessions (
    chat_id          BIGINT PRIMARY KEY,
    state            VARCHAR(50)  NOT NULL DEFAULT 'IDLE',
    topic            VARCHAR(50),
    current_question TEXT
);
