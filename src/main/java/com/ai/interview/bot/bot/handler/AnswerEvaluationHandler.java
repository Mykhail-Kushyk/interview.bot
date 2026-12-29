package com.ai.interview.bot.bot.handler;

import com.ai.interview.bot.claude.ClaudeService;
import com.ai.interview.bot.claude.EvaluationResult;
import com.ai.interview.bot.domain.AnswerRecord;
import com.ai.interview.bot.domain.SessionState;
import com.ai.interview.bot.domain.UserSession;
import com.ai.interview.bot.repository.AnswerRecordRepository;
import com.ai.interview.bot.session.SessionService;
import com.ai.interview.bot.session.SubtopicService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.List;

@Slf4j
@Component
public class AnswerEvaluationHandler implements StateHandler {

    private final SessionService sessionService;
    private final ClaudeService claudeService;
    private final SubtopicService subtopicService;
    private final AnswerRecordRepository answerRecordRepository;

    public AnswerEvaluationHandler(SessionService sessionService,
                                   ClaudeService claudeService,
                                   SubtopicService subtopicService,
                                   AnswerRecordRepository answerRecordRepository) {
        this.sessionService = sessionService;
        this.claudeService = claudeService;
        this.subtopicService = subtopicService;
        this.answerRecordRepository = answerRecordRepository;
    }

    @Override
    public SessionState state() {
        return SessionState.AWAITING_ANSWER;
    }

    @Override
    public void handle(Update update, AbsSender bot) {
        long chatId = update.getMessage().getChatId();
        String userAnswer = update.getMessage().getText();
        UserSession session = sessionService.getOrCreate(chatId);

        send(chatId, "Evaluating your answer...", bot);

        EvaluationResult result;
        try {
            result = claudeService.evaluateAnswer(session.getTopic(), session.getCurrentQuestion(), userAnswer, session.getLevel());
        } catch (Exception e) {
            log.error("Failed to evaluate answer for chatId={}", chatId, e);
            send(chatId, "Sorry, failed to evaluate your answer. Please try again.", bot);
            return;
        }

        answerRecordRepository.save(new AnswerRecord(
                chatId,
                session.getTopic(),
                session.getCurrentSubtopic(),
                result.verdict(),
                session.getCurrentQuestion()
        ));
        log.info("Answer evaluated: chatId={}, subtopic={}, verdict={}",
                chatId, session.getCurrentSubtopic(), result.verdict());

        sendHtml(chatId, result.feedback(), bot);
        send(chatId, "Generating next question...", bot);

        String nextSubtopic = subtopicService.nextSubtopic(chatId, session.getTopic());
        List<String> previous = subtopicService.previousQuestions(chatId, session.getTopic());

        String nextQuestion = null;
        try {
            nextQuestion = claudeService.generateQuestion(session.getTopic(), nextSubtopic, previous, session.getLevel());
        } catch (Exception e) {
            log.error("Failed to generate next question for chatId={}", chatId, e);
        }
        if (nextQuestion == null || nextQuestion.isBlank()) {
            send(chatId, "Sorry, failed to generate next question. Send a topic name to pick a new one, or /start to restart.", bot);
            sessionService.reset(chatId);
            return;
        }

        session.setCurrentQuestion(nextQuestion);
        session.setCurrentSubtopic(nextSubtopic);
        sessionService.save(session);
        send(chatId, nextQuestion, bot);
    }

    private void send(long chatId, String text, AbsSender bot) {
        try {
            bot.execute(SendMessage.builder().chatId(chatId).text(text).build());
        } catch (TelegramApiException e) {
            throw new RuntimeException("Failed to send message", e);
        }
    }

    private void sendHtml(long chatId, String text, AbsSender bot) {
        try {
            bot.execute(SendMessage.builder().chatId(chatId).text(text).parseMode("HTML").build());
        } catch (TelegramApiException e) {
            log.warn("HTML send failed, retrying as plain text. Error: {}", e.getMessage());
            send(chatId, text, bot);
        }
    }
}
