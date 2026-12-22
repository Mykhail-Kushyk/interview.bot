package com.ai.interview.bot.bot.handler;

import com.ai.interview.bot.domain.SessionState;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.bots.AbsSender;

public interface StateHandler {
    SessionState state();
    void handle(Update update, AbsSender bot);
}
