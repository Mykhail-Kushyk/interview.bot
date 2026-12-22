package com.ai.interview.bot.bot.handler;

import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.bots.AbsSender;

public interface CommandHandler {
    String command();
    void handle(Update update, AbsSender bot);
}
