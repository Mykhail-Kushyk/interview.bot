CREATE TABLE answer_records (
    id          BIGSERIAL PRIMARY KEY,
    chat_id     BIGINT       NOT NULL,
    topic       VARCHAR(50)  NOT NULL,
    verdict     VARCHAR(20)  NOT NULL,
    answered_at TIMESTAMP    NOT NULL
);

CREATE INDEX idx_answer_records_chat_id ON answer_records (chat_id);
