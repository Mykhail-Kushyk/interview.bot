package com.ai.interview.bot.bot.handler;

import com.ai.interview.bot.domain.AnswerRecord;
import com.ai.interview.bot.domain.Topic;
import com.ai.interview.bot.domain.Verdict;
import com.ai.interview.bot.repository.AnswerRecordRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StatsCommandHandlerTest {

    private final AnswerRecordRepository repository = mock(AnswerRecordRepository.class);
    private final AbsSender bot = mock(AbsSender.class);
    private final StatsCommandHandler handler = new StatsCommandHandler(repository);

    @Test
    void handleSendsNoAnswersMessageWhenHistoryIsEmpty() {
        when(repository.findByChatId(1L)).thenReturn(List.of());

        String text = handleAndCaptureText(1L);

        assertThat(text).isEqualTo("No answers recorded yet. Pick a topic and start practicing!");
    }

    @Test
    void handleFlagsASubtopicWhenWrongAnswersMeetOrExceedCorrectOnes() {
        when(repository.findByChatId(1L)).thenReturn(List.of(
                record("Collections", Verdict.WRONG),
                record("Collections", Verdict.WRONG),
                record("Collections", Verdict.CORRECT)
        ));

        String text = handleAndCaptureText(1L);

        assertThat(text).contains("Collections:").contains("*");
    }

    @Test
    void handleDoesNotFlagASubtopicWhenCorrectOutnumbersWrong() {
        when(repository.findByChatId(1L)).thenReturn(List.of(
                record("Collections", Verdict.WRONG),
                record("Collections", Verdict.CORRECT),
                record("Collections", Verdict.CORRECT),
                record("Collections", Verdict.CORRECT)
        ));

        String text = handleAndCaptureText(1L);

        String collectionsLine = lineContaining(text, "Collections:");
        assertThat(collectionsLine).doesNotContain("*");
    }

    /**
     * Documents a judgment call rather than a confirmed bug: a subtopic that's always
     * PARTIAL (never outright WRONG) never gets the "needs attention" marker, since the
     * marker only triggers on wrong > 0 && wrong >= correct. Worth revisiting, but not
     * obviously "wrong" without deciding what PARTIAL should weigh as.
     */
    @Test
    void handleDoesNotFlagAnAllPartialSubtopicEvenThoughItsNeverCorrect() {
        when(repository.findByChatId(1L)).thenReturn(List.of(
                record("Collections", Verdict.PARTIAL),
                record("Collections", Verdict.PARTIAL),
                record("Collections", Verdict.PARTIAL)
        ));

        String text = handleAndCaptureText(1L);

        String collectionsLine = lineContaining(text, "Collections:");
        assertThat(collectionsLine).doesNotContain("*");
    }

    @Test
    void handleListsTopicsInDeclaredEnumOrderRegardlessOfInsertionOrder() {
        when(repository.findByChatId(1L)).thenReturn(List.of(
                record(Topic.SQL, "Joins", Verdict.CORRECT),
                record(Topic.JAVA, "Collections", Verdict.CORRECT)
        ));

        String text = handleAndCaptureText(1L);

        assertThat(text.indexOf("Java")).isLessThan(text.indexOf("SQL"));
    }

    /**
     * Documents a real gap: a subtopic name stored in history that no longer appears in
     * TopicSubtopics' current list (e.g. after a rename) silently disappears from /stats,
     * since the render loop iterates the static subtopic list, not the recorded data.
     */
    @Test
    void handleSilentlyDropsHistoryForASubtopicNotInTheCurrentStaticList() {
        when(repository.findByChatId(1L)).thenReturn(List.of(
                record("RenamedOrRemovedSubtopic", Verdict.WRONG)
        ));

        String text = handleAndCaptureText(1L);

        assertThat(text).contains("Java").doesNotContain("RenamedOrRemovedSubtopic");
    }

    private static AnswerRecord record(String subtopic, Verdict verdict) {
        return record(Topic.JAVA, subtopic, verdict);
    }

    private static AnswerRecord record(Topic topic, String subtopic, Verdict verdict) {
        return new AnswerRecord(1L, topic, subtopic, verdict, "question text");
    }

    private static String lineContaining(String text, String needle) {
        return text.lines().filter(line -> line.contains(needle)).findFirst()
                .orElseThrow(() -> new AssertionError("No line containing \"" + needle + "\" in:\n" + text));
    }

    private String handleAndCaptureText(long chatId) {
        Update update = TelegramFixtures.updateWithText(chatId, "/stats");
        handler.handle(update, bot);

        try {
            ArgumentCaptor<SendMessage> captor = ArgumentCaptor.forClass(SendMessage.class);
            verify(bot).execute(captor.capture());
            return captor.getValue().getText();
        } catch (TelegramApiException e) {
            throw new AssertionError(e); // never thrown by the mock in practice — satisfies the checked signature
        }
    }
}
