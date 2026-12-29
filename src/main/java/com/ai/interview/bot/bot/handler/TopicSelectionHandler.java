package com.ai.interview.bot.bot.handler;

import com.ai.interview.bot.domain.SessionState;
import com.ai.interview.bot.domain.Topic;
import com.ai.interview.bot.domain.UserSession;
import com.ai.interview.bot.session.SessionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Slf4j
@Component
public class TopicSelectionHandler implements StateHandler {

    private static final String LEVEL_PROMPT =
            "Choose your level:\n• Junior\n• Middle\n• Senior";

    private final SessionService sessionService;

    public TopicSelectionHandler(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @Override
    public SessionState state() {
        return SessionState.IDLE;
    }

    @Override
    public void handle(Update update, AbsSender bot) {
        long chatId = update.getMessage().getChatId();
        String input = update.getMessage().getText();

        Topic.fromInput(input).ifPresentOrElse(
                topic -> pickTopic(chatId, topic, bot),
                () -> send(chatId, "Please pick a topic: Java, SQL, or System Design.", bot)
        );
    }

    private void pickTopic(long chatId, Topic topic, AbsSender bot) {
        UserSession session = sessionService.getOrCreate(chatId);
        session.setTopic(topic);
        session.setState(SessionState.AWAITING_LEVEL);
        sessionService.save(session);
        log.info("Topic chosen: chatId={}, topic={}", chatId, topic);

        send(chatId, LEVEL_PROMPT, bot);
    }

    private void send(long chatId, String text, AbsSender bot) {
        try {
            bot.execute(SendMessage.builder().chatId(chatId).text(text).build());
        } catch (TelegramApiException e) {
            throw new RuntimeException("Failed to send message", e);
        }
    }
}
