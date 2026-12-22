package com.ai.interview.bot.bot.handler;

import com.ai.interview.bot.domain.AnswerRecord;
import com.ai.interview.bot.domain.Topic;
import com.ai.interview.bot.domain.TopicSubtopics;
import com.ai.interview.bot.domain.Verdict;
import com.ai.interview.bot.repository.AnswerRecordRepository;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class StatsCommandHandler implements CommandHandler {

    private final AnswerRecordRepository answerRecordRepository;

    public StatsCommandHandler(AnswerRecordRepository answerRecordRepository) {
        this.answerRecordRepository = answerRecordRepository;
    }

    @Override
    public String command() {
        return "/stats";
    }

    @Override
    public void handle(Update update, AbsSender bot) {
        long chatId = update.getMessage().getChatId();
        send(chatId, buildStats(chatId), bot);
    }

    private String buildStats(long chatId) {
        List<AnswerRecord> all = answerRecordRepository.findByChatId(chatId);
        if (all.isEmpty()) {
            return "No answers recorded yet. Pick a topic and start practicing!";
        }

        Map<Topic, List<AnswerRecord>> byTopic = all.stream()
                .collect(Collectors.groupingBy(AnswerRecord::getTopic));

        StringBuilder sb = new StringBuilder("Your stats:\n");

        for (Topic topic : Topic.values()) {
            List<AnswerRecord> topicRecords = byTopic.get(topic);
            if (topicRecords == null || topicRecords.isEmpty()) continue;

            sb.append("\n").append(topic.getDisplayName())
              .append(" — ").append(topicRecords.size()).append(" answered\n");

            Map<String, List<AnswerRecord>> bySubtopic = topicRecords.stream()
                    .filter(r -> r.getSubtopic() != null)
                    .collect(Collectors.groupingBy(AnswerRecord::getSubtopic));

            for (String subtopic : TopicSubtopics.forTopic(topic)) {
                List<AnswerRecord> subtopicRecords = bySubtopic.get(subtopic);
                if (subtopicRecords == null || subtopicRecords.isEmpty()) continue;

                long correct = count(subtopicRecords, Verdict.CORRECT);
                long partial = count(subtopicRecords, Verdict.PARTIAL);
                long wrong   = count(subtopicRecords, Verdict.WRONG);

                sb.append(String.format("  %-24s %d correct, %d partial, %d wrong%s%n",
                        subtopic + ":", correct, partial, wrong,
                        wrong > 0 && wrong >= correct ? "  *" : ""));
            }
        }

        sb.append("\n* = subtopic needs attention");
        return sb.toString().strip();
    }

    private long count(List<AnswerRecord> records, Verdict verdict) {
        return records.stream().filter(r -> r.getVerdict() == verdict).count();
    }

    private void send(long chatId, String text, AbsSender bot) {
        try {
            bot.execute(SendMessage.builder().chatId(chatId).text(text).build());
        } catch (TelegramApiException e) {
            throw new RuntimeException("Failed to send message", e);
        }
    }
}
