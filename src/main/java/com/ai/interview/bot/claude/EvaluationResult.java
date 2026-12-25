package com.ai.interview.bot.claude;

import com.ai.interview.bot.domain.Verdict;

public record EvaluationResult(String feedback, Verdict verdict) {

    /** Telegram rejects longer messages. The prompt asks for less, but Claude may not comply. */
    static final int TELEGRAM_MESSAGE_LIMIT = 4096;

    public EvaluationResult {
        if (feedback == null || feedback.isBlank()) {
            throw new IllegalStateException("Claude returned an evaluation without feedback");
        }
        if (feedback.length() > TELEGRAM_MESSAGE_LIMIT) {
            throw new IllegalStateException("Claude returned feedback too long for one Telegram message");
        }
        if (verdict == null) {
            throw new IllegalStateException("Claude returned an evaluation without a verdict");
        }
    }
}
