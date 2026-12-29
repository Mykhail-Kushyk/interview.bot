package com.ai.interview.bot.bot.handler;

import com.ai.interview.bot.claude.ClaudeService;
import com.ai.interview.bot.domain.Level;
import com.ai.interview.bot.domain.SessionState;
import com.ai.interview.bot.domain.UserSession;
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
public class LevelSelectionHandler implements StateHandler {

    private final SessionService sessionService;
    private final ClaudeService claudeService;
    private final SubtopicService subtopicService;

    public LevelSelectionHandler(SessionService sessionService,
                                 ClaudeService claudeService,
                                 SubtopicService subtopicService) {
        this.sessionService = sessionService;
        this.claudeService = claudeService;
        this.subtopicService = subtopicService;
    }

    @Override
    public SessionState state() {
        return SessionState.AWAITING_LEVEL;
    }

    @Override
    public void handle(Update update, AbsSender bot) {
        long chatId = update.getMessage().getChatId();
        String input = update.getMessage().getText();

        Level.fromInput(input).ifPresentOrElse(
                level -> startSession(chatId, level, bot),
                () -> send(chatId, "Please choose a level: Junior, Middle, or Senior.", bot)
        );
    }

    private void startSession(long chatId, Level level, AbsSender bot) {
        UserSession session = sessionService.getOrCreate(chatId);
        session.setLevel(level);
        log.info("Level chosen: chatId={}, level={}", chatId, level);
        send(chatId, "Generating a " + level.getDisplayName() + " " +
                session.getTopic().getDisplayName() + " question...", bot);

        String subtopic = subtopicService.nextSubtopic(chatId, session.getTopic());
        List<String> previous = subtopicService.previousQuestions(chatId, session.getTopic());

        String question = null;
        try {
            question = claudeService.generateQuestion(session.getTopic(), subtopic, previous, level);
        } catch (Exception e) {
            log.error("Failed to generate question for chatId={}", chatId, e);
        }
        if (question == null || question.isBlank()) {
            send(chatId, "Sorry, failed to generate a question. Please try again.", bot);
            return;
        }

        session.setState(SessionState.AWAITING_ANSWER);
        session.setCurrentQuestion(question);
        session.setCurrentSubtopic(subtopic);
        sessionService.save(session);

        send(chatId, question, bot);
    }

    private void send(long chatId, String text, AbsSender bot) {
        try {
            bot.execute(SendMessage.builder().chatId(chatId).text(text).build());
        } catch (TelegramApiException e) {
            throw new RuntimeException("Failed to send message", e);
        }
    }
}
