package com.ai.interview.bot.bot;

import com.ai.interview.bot.bot.handler.CommandHandler;
import com.ai.interview.bot.bot.handler.StateHandler;
import com.ai.interview.bot.domain.SessionState;
import com.ai.interview.bot.session.SessionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.bots.AbsSender;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
public class BotDispatcher {

    private final Map<String, CommandHandler> commandHandlers;
    private final Map<SessionState, StateHandler> stateHandlers;
    private final SessionService sessionService;

    public BotDispatcher(List<CommandHandler> commandHandlers,
                         List<StateHandler> stateHandlers,
                         SessionService sessionService) {
        this.commandHandlers = commandHandlers.stream()
                .collect(Collectors.toMap(CommandHandler::command, h -> h));
        this.stateHandlers = stateHandlers.stream()
                .collect(Collectors.toMap(StateHandler::state, h -> h));
        this.sessionService = sessionService;
    }

    public void dispatch(Update update, AbsSender bot) {
        if (!update.hasMessage() || !update.getMessage().hasText()) return;

        String text = update.getMessage().getText().trim();
        long chatId = update.getMessage().getChatId();

        if (text.startsWith("/")) {
            String command = text.split("@")[0].split(" ")[0];
            CommandHandler handler = commandHandlers.get(command);
            if (handler == null) {
                log.warn("Unknown command ignored: chatId={}, command={}", chatId, command);
                return;
            }
            log.info("Command received: chatId={}, command={}", chatId, command);
            handler.handle(update, bot);
        } else {
            SessionState state = sessionService.getOrCreate(chatId).getState();
            log.info("Message received: chatId={}, state={}", chatId, state);
            StateHandler handler = stateHandlers.get(state);
            if (handler != null) handler.handle(update, bot);
        }
    }
}
