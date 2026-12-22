package com.ai.interview.bot.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Entity
@Table(name = "answer_records")
public class AnswerRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long chatId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Topic topic;

    private String subtopic;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Verdict verdict;

    @Column(columnDefinition = "TEXT")
    private String questionText;

    @Column(nullable = false)
    private LocalDateTime answeredAt;

    public AnswerRecord(Long chatId, Topic topic, String subtopic, Verdict verdict, String questionText) {
        this.chatId = chatId;
        this.topic = topic;
        this.subtopic = subtopic;
        this.verdict = verdict;
        this.questionText = questionText;
        this.answeredAt = LocalDateTime.now();
    }
}
