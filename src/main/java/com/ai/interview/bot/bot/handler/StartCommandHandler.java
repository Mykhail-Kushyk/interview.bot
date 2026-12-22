package com.ai.interview.bot.bot.handler;

import com.ai.interview.bot.session.SessionService;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Component
public class StartCommandHandler implements CommandHandler {

    private static final String WELCOME =
            "Welcome! I'm your personal IT interview coach.\n\n" +
            "Pick a topic to start practicing:\n" +
            "• Java\n" +
            "• SQL\n" +
            "• System Design\n\n" +
            "You'll then choose your level (Junior / Middle / Senior) " +
            "and I'll generate questions tailored to it.";

    private final SessionService sessionService;

    public StartCommandHandler(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @Override
    public String command() {
        return "/start";
    }

    @Override
    public void handle(Update update, AbsSender bot) {
        long chatId = update.getMessage().getChatId();
        sessionService.reset(chatId);
        try {
            bot.execute(SendMessage.builder().chatId(chatId).text(WELCOME).build());
        } catch (TelegramApiException e) {
            throw new RuntimeException("Failed to send /start reply", e);
        }
    }
}
