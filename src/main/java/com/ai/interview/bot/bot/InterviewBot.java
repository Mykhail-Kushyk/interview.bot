package com.ai.interview.bot.bot;

import com.ai.interview.bot.config.BotProperties;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.objects.Update;

@Component
public class InterviewBot extends TelegramLongPollingBot {

    private final String username;
    private final BotDispatcher dispatcher;

    public InterviewBot(BotProperties props, BotDispatcher dispatcher) {
        super(props.getToken());
        this.username = props.getUsername();
        this.dispatcher = dispatcher;
    }

    @Override
    public void onUpdateReceived(Update update) {
        dispatcher.dispatch(update, this);
    }

    @Override
    public String getBotUsername() {
        return username;
    }
}
