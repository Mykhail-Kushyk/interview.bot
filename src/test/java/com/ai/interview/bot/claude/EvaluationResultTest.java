package com.ai.interview.bot.claude;

import com.ai.interview.bot.domain.Verdict;
import org.junit.jupiter.api.Test;

import static com.ai.interview.bot.claude.EvaluationResult.TELEGRAM_MESSAGE_LIMIT;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EvaluationResultTest {

    @Test
    void acceptsFeedbackThatJustFitsInOneMessage() {
        String feedback = "a".repeat(TELEGRAM_MESSAGE_LIMIT);

        assertThatCode(() -> new EvaluationResult(feedback, Verdict.CORRECT)).doesNotThrowAnyException();
    }

    @Test
    void rejectsFeedbackTooLongForOneMessage() {
        String feedback = "a".repeat(TELEGRAM_MESSAGE_LIMIT + 1);

        assertThatThrownBy(() -> new EvaluationResult(feedback, Verdict.CORRECT))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("too long");
    }

    @Test
    void rejectsBlankFeedback() {
        assertThatThrownBy(() -> new EvaluationResult(" ", Verdict.CORRECT))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("without feedback");
    }

    @Test
    void rejectsMissingVerdict() {
        assertThatThrownBy(() -> new EvaluationResult("Looks good", null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("without a verdict");
    }
}
