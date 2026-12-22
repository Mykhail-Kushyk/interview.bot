package com.ai.interview.bot.repository;

import com.ai.interview.bot.domain.AnswerRecord;
import com.ai.interview.bot.domain.Topic;
import com.ai.interview.bot.domain.Verdict;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnswerRecordRepository extends JpaRepository<AnswerRecord, Long> {

    List<AnswerRecord> findByChatId(Long chatId);

    List<AnswerRecord> findByChatIdAndTopic(Long chatId, Topic topic);

    long countByChatIdAndTopicAndVerdict(Long chatId, Topic topic, Verdict verdict);

    long countByChatIdAndTopic(Long chatId, Topic topic);
}
