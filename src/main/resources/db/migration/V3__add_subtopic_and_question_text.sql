ALTER TABLE answer_records ADD COLUMN question_text TEXT;
ALTER TABLE answer_records ADD COLUMN subtopic VARCHAR(100);

ALTER TABLE user_sessions ADD COLUMN current_subtopic VARCHAR(100);
