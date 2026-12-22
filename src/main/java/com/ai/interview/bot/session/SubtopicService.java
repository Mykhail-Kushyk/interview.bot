package com.ai.interview.bot.session;

import com.ai.interview.bot.domain.AnswerRecord;
import com.ai.interview.bot.domain.Topic;
import com.ai.interview.bot.domain.TopicSubtopics;
import com.ai.interview.bot.domain.Verdict;
import com.ai.interview.bot.repository.AnswerRecordRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.stream.Collectors;

@Service
public class SubtopicService {

    private final AnswerRecordRepository answerRecordRepository;

    public SubtopicService(AnswerRecordRepository answerRecordRepository) {
        this.answerRecordRepository = answerRecordRepository;
    }

    public String nextSubtopic(long chatId, Topic topic) {
        List<String> all = TopicSubtopics.forTopic(topic);
        List<AnswerRecord> history = answerRecordRepository.findByChatIdAndTopic(chatId, topic);

        Map<String, Long> countBySubtopic = history.stream()
                .filter(r -> r.getSubtopic() != null)
                .collect(Collectors.groupingBy(AnswerRecord::getSubtopic, Collectors.counting()));

        List<String> uncovered = all.stream()
                .filter(s -> !countBySubtopic.containsKey(s))
                .toList();

        if (!uncovered.isEmpty()) {
            return uncovered.get(new Random().nextInt(uncovered.size()));
        }

        // All subtopics covered — target the weakest one
        return all.stream()
                .max(Comparator.comparingDouble(s -> weaknessScore(s, history)))
                .orElse(all.getFirst());
    }

    public List<String> previousQuestions(long chatId, Topic topic) {
        return answerRecordRepository.findByChatIdAndTopic(chatId, topic).stream()
                .map(AnswerRecord::getQuestionText)
                .filter(Objects::nonNull)
                .toList();
    }

    private double weaknessScore(String subtopic, List<AnswerRecord> history) {
        List<AnswerRecord> records = history.stream()
                .filter(r -> subtopic.equals(r.getSubtopic()))
                .toList();
        if (records.isEmpty()) return 0;

        long wrong = records.stream().filter(r -> r.getVerdict() == Verdict.WRONG).count();
        long partial = records.stream().filter(r -> r.getVerdict() == Verdict.PARTIAL).count();
        return (wrong * 2.0 + partial) / records.size();
    }
}
