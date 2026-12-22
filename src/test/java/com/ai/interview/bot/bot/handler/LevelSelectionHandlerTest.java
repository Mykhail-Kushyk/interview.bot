package com.ai.interview.bot.bot.handler;

import com.ai.interview.bot.claude.ClaudeService;
import com.ai.interview.bot.domain.Level;
import com.ai.interview.bot.domain.SessionState;
import com.ai.interview.bot.domain.Topic;
import com.ai.interview.bot.domain.UserSession;
import com.ai.interview.bot.session.SessionService;
import com.ai.interview.bot.session.SubtopicService;
import org.junit.jupiter.api.Test;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.bots.AbsSender;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LevelSelectionHandlerTest {

    private final SessionService sessionService = mock(SessionService.class);
    private final ClaudeService claudeService = mock(ClaudeService.class);
    private final SubtopicService subtopicService = mock(SubtopicService.class);
    private final AbsSender bot = mock(AbsSender.class);

    private final LevelSelectionHandler handler =
            new LevelSelectionHandler(sessionService, claudeService, subtopicService);

    /**
     * RED: generateQuestion can legitimately return a blank/null question (a valid
     * structured-output response with an empty "question" field isn't an exception —
     * Spring AI only throws when the response can't be parsed at all). Nothing here
     * validates the result before handing it to Telegram's SendMessage, whose builder
     * rejects a null text via Lombok's @NonNull — same crash shape as the original
     * production NPE, just a different trigger that was never closed off.
     * Expected to fail today; should pass once a defensive check is added.
     */
    @Test
    void handleDoesNotCrashWhenGeneratedQuestionIsBlank() {
        UserSession session = new UserSession(1L);
        session.setTopic(Topic.JAVA);
        session.setState(SessionState.AWAITING_LEVEL);

        when(sessionService.getOrCreate(1L)).thenReturn(session);
        when(subtopicService.nextSubtopic(anyLong(), any())).thenReturn("Collections");
        when(subtopicService.previousQuestions(anyLong(), any())).thenReturn(List.of());
        when(claudeService.generateQuestion(any(), any(), any(), any())).thenReturn(null);

        Update update = TelegramFixtures.updateWithText(1L, "Middle");

        assertThatCode(() -> handler.handle(update, bot)).doesNotThrowAnyException();
    }

    @Test
    void handleGeneratesQuestionAndAdvancesStateOnValidLevel() {
        UserSession session = new UserSession(1L);
        session.setTopic(Topic.JAVA);
        session.setState(SessionState.AWAITING_LEVEL);

        when(sessionService.getOrCreate(1L)).thenReturn(session);
        when(subtopicService.nextSubtopic(1L, Topic.JAVA)).thenReturn("Collections");
        when(subtopicService.previousQuestions(1L, Topic.JAVA)).thenReturn(List.of());
        when(claudeService.generateQuestion(Topic.JAVA, "Collections", List.of(), Level.MIDDLE))
                .thenReturn("What is the difference between ArrayList and LinkedList?");

        Update update = TelegramFixtures.updateWithText(1L, "Middle");

        handler.handle(update, bot);

        assertThat(session.getState()).isEqualTo(SessionState.AWAITING_ANSWER);
        assertThat(session.getCurrentQuestion()).isEqualTo("What is the difference between ArrayList and LinkedList?");
        assertThat(session.getCurrentSubtopic()).isEqualTo("Collections");
    }

    @Test
    void handleOnInvalidLevelRePromptsWithoutTouchingClaudeOrSubtopicService() {
        Update update = TelegramFixtures.updateWithText(1L, "Expert");

        handler.handle(update, bot);

        verifyNoInteractions(claudeService, subtopicService);
    }

    /**
     * Documents a real latent gap: this method assumes session.getTopic() is already set
     * (it always is on the normal flow, since TopicSelectionHandler sets it before this
     * state is reachable) but never defends against it being null if that invariant is
     * ever broken by a future change. No try/catch here either, unlike AnswerEvaluationHandler.
     */
    @Test
    void handleThrowsNpeIfSessionHasNoTopicSet() {
        UserSession session = new UserSession(1L);
        session.setState(SessionState.AWAITING_LEVEL); // topic left null

        when(sessionService.getOrCreate(1L)).thenReturn(session);

        Update update = TelegramFixtures.updateWithText(1L, "Middle");

        assertThatThrownBy(() -> handler.handle(update, bot)).isInstanceOf(NullPointerException.class);
    }
}
