package com.ai.interview.bot.bot.handler;

import com.ai.interview.bot.claude.ClaudeService;
import com.ai.interview.bot.claude.EvaluationResult;
import com.ai.interview.bot.domain.AnswerRecord;
import com.ai.interview.bot.domain.SessionState;
import com.ai.interview.bot.domain.Topic;
import com.ai.interview.bot.domain.UserSession;
import com.ai.interview.bot.domain.Verdict;
import com.ai.interview.bot.repository.AnswerRecordRepository;
import com.ai.interview.bot.session.SessionService;
import com.ai.interview.bot.session.SubtopicService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AnswerEvaluationHandlerTest {

    private final SessionService sessionService = mock(SessionService.class);
    private final ClaudeService claudeService = mock(ClaudeService.class);
    private final SubtopicService subtopicService = mock(SubtopicService.class);
    private final AnswerRecordRepository answerRecordRepository = mock(AnswerRecordRepository.class);
    private final AbsSender bot = mock(AbsSender.class);

    private final AnswerEvaluationHandler handler = new AnswerEvaluationHandler(
            sessionService, claudeService, subtopicService, answerRecordRepository);

    /**
     * RED: evaluateAnswer succeeds, but the follow-up generateQuestion call returns a
     * blank/null question without throwing. The try/catch around generateQuestion only
     * protects against it throwing — it does nothing once a "successful" blank result
     * reaches session.setCurrentQuestion()/send(), which then crashes building the
     * Telegram SendMessage (@NonNull text). Same bug shape as the original production
     * NPE on this exact code path, still open.
     * Expected to fail today; should pass once a defensive check is added.
     */
    @Test
    void handleDoesNotCrashWhenNextQuestionIsBlank() {
        UserSession session = new UserSession(1L);
        session.setTopic(Topic.JAVA);
        session.setState(SessionState.AWAITING_ANSWER);
        session.setCurrentQuestion("What is a HashMap?");
        session.setCurrentSubtopic("Collections");

        when(sessionService.getOrCreate(1L)).thenReturn(session);
        when(claudeService.evaluateAnswer(any(), any(), any(), any()))
                .thenReturn(new EvaluationResult("<b>Correct</b>\n- looks fine", Verdict.CORRECT));
        when(subtopicService.nextSubtopic(anyLong(), any())).thenReturn("Concurrency");
        when(subtopicService.previousQuestions(anyLong(), any())).thenReturn(List.of());
        when(claudeService.generateQuestion(any(), any(), any(), any())).thenReturn(null);

        Update update = TelegramFixtures.updateWithText(1L, "It's a key-value store.");

        assertThatCode(() -> handler.handle(update, bot)).doesNotThrowAnyException();
    }

    @Test
    void handleSavesAnswerRecordUsingTheQuestionJustAnsweredNotTheNextOne() {
        UserSession session = new UserSession(1L);
        session.setTopic(Topic.JAVA);
        session.setState(SessionState.AWAITING_ANSWER);
        session.setCurrentQuestion("What is a HashMap?");
        session.setCurrentSubtopic("Collections");

        when(sessionService.getOrCreate(1L)).thenReturn(session);
        when(claudeService.evaluateAnswer(any(), any(), any(), any()))
                .thenReturn(new EvaluationResult("<b>Correct</b>\n- looks fine", Verdict.CORRECT));
        when(subtopicService.nextSubtopic(anyLong(), any())).thenReturn("Concurrency");
        when(subtopicService.previousQuestions(anyLong(), any())).thenReturn(List.of());
        when(claudeService.generateQuestion(any(), any(), any(), any()))
                .thenReturn("What is a deadlock?");

        Update update = TelegramFixtures.updateWithText(1L, "It's a key-value store.");

        handler.handle(update, bot);

        ArgumentCaptor<AnswerRecord> captor = ArgumentCaptor.forClass(AnswerRecord.class);
        verify(answerRecordRepository).save(captor.capture());
        AnswerRecord saved = captor.getValue();
        assertThat(saved.getQuestionText()).isEqualTo("What is a HashMap?");
        assertThat(saved.getSubtopic()).isEqualTo("Collections");
        assertThat(saved.getVerdict()).isEqualTo(Verdict.CORRECT);

        // Session has since moved on to the next question.
        assertThat(session.getCurrentQuestion()).isEqualTo("What is a deadlock?");
        assertThat(session.getCurrentSubtopic()).isEqualTo("Concurrency");
    }

    @Test
    void handleOnEvaluationFailureSendsGracefulMessageAndSavesNothing() {
        UserSession session = new UserSession(1L);
        session.setTopic(Topic.JAVA);
        session.setState(SessionState.AWAITING_ANSWER);
        session.setCurrentQuestion("What is a HashMap?");
        when(sessionService.getOrCreate(1L)).thenReturn(session);
        when(claudeService.evaluateAnswer(any(), any(), any(), any()))
                .thenThrow(new RuntimeException("Claude response didn't match the expected shape"));

        Update update = TelegramFixtures.updateWithText(1L, "It's a key-value store.");

        assertThatCode(() -> handler.handle(update, bot)).doesNotThrowAnyException();

        verifyNoInteractions(answerRecordRepository, subtopicService);
        verify(claudeService, never()).generateQuestion(any(), any(), any(), any());
    }

    @Test
    void handleOnNextQuestionFailureStillSavesTheAnswerAndResetsSession() {
        UserSession session = new UserSession(1L);
        session.setTopic(Topic.JAVA);
        session.setState(SessionState.AWAITING_ANSWER);
        session.setCurrentQuestion("What is a HashMap?");
        session.setCurrentSubtopic("Collections");
        when(sessionService.getOrCreate(1L)).thenReturn(session);
        when(claudeService.evaluateAnswer(any(), any(), any(), any()))
                .thenReturn(new EvaluationResult("<b>Correct</b>\n- looks fine", Verdict.CORRECT));
        when(subtopicService.nextSubtopic(anyLong(), any())).thenReturn("Concurrency");
        when(subtopicService.previousQuestions(anyLong(), any())).thenReturn(List.of());
        when(claudeService.generateQuestion(any(), any(), any(), any()))
                .thenThrow(new RuntimeException("Claude response didn't match the expected shape"));

        Update update = TelegramFixtures.updateWithText(1L, "It's a key-value store.");

        assertThatCode(() -> handler.handle(update, bot)).doesNotThrowAnyException();

        verify(answerRecordRepository).save(any(AnswerRecord.class));
        verify(sessionService).reset(1L);
    }

    @Test
    void sendHtmlFallsBackToPlainTextWhenHtmlSendFails() throws TelegramApiException {
        UserSession session = new UserSession(1L);
        session.setTopic(Topic.JAVA);
        session.setState(SessionState.AWAITING_ANSWER);
        session.setCurrentQuestion("What is a HashMap?");
        session.setCurrentSubtopic("Collections");
        when(sessionService.getOrCreate(1L)).thenReturn(session);
        when(claudeService.evaluateAnswer(any(), any(), any(), any()))
                .thenReturn(new EvaluationResult("<b>Correct</b>\n- looks fine", Verdict.CORRECT));
        when(subtopicService.nextSubtopic(anyLong(), any())).thenReturn("Concurrency");
        when(subtopicService.previousQuestions(anyLong(), any())).thenReturn(List.of());
        when(claudeService.generateQuestion(any(), any(), any(), any())).thenReturn("What is a deadlock?");

        // Only the HTML-mode send (the feedback message) should ever fail and retry as plain text.
        when(bot.execute(any(SendMessage.class))).thenAnswer(invocation -> {
            SendMessage message = invocation.getArgument(0);
            if ("HTML".equals(message.getParseMode())) {
                throw new TelegramApiException("bad parse_mode");
            }
            return null;
        });

        Update update = TelegramFixtures.updateWithText(1L, "It's a key-value store.");

        assertThatCode(() -> handler.handle(update, bot)).doesNotThrowAnyException();

        verify(bot, times(1)).execute(argThat(m -> "HTML".equals(m.getParseMode())));
        verify(bot, times(1)).execute(argThat(m ->
                m.getParseMode() == null && "<b>Correct</b>\n- looks fine".equals(m.getText())));
    }

    @Test
    void sendHtmlPropagatesWhenBothTheHtmlAndPlainTextFallbackFail() throws TelegramApiException {
        UserSession session = new UserSession(1L);
        session.setTopic(Topic.JAVA);
        session.setState(SessionState.AWAITING_ANSWER);
        session.setCurrentQuestion("What is a HashMap?");
        session.setCurrentSubtopic("Collections");
        when(sessionService.getOrCreate(1L)).thenReturn(session);
        when(claudeService.evaluateAnswer(any(), any(), any(), any()))
                .thenReturn(new EvaluationResult("<b>Correct</b>\n- looks fine", Verdict.CORRECT));

        when(bot.execute(any(SendMessage.class))).thenThrow(new TelegramApiException("always fails"));

        Update update = TelegramFixtures.updateWithText(1L, "It's a key-value store.");

        assertThatThrownBy(() -> handler.handle(update, bot)).isInstanceOf(RuntimeException.class);
    }

    private static org.telegram.telegrambots.meta.api.methods.send.SendMessage argThat(
            java.util.function.Predicate<org.telegram.telegrambots.meta.api.methods.send.SendMessage> predicate) {
        return org.mockito.ArgumentMatchers.argThat(predicate::test);
    }
}
