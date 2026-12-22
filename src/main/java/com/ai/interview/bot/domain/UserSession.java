package com.ai.interview.bot.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Entity
@Table(name = "user_sessions")
public class UserSession {

    @Id
    private Long chatId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SessionState state = SessionState.IDLE;

    @Enumerated(EnumType.STRING)
    private Topic topic;

    @Column(columnDefinition = "TEXT")
    private String currentQuestion;

    private String currentSubtopic;

    @Enumerated(EnumType.STRING)
    private Level level;

    public UserSession(long chatId) {
        this.chatId = chatId;
    }
}
